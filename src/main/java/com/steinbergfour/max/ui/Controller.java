package com.steinbergfour.max.ui;

import com.steinbergfour.max.Main;
import com.steinbergfour.max.control.ControllerEvent;
import com.steinbergfour.max.control.HotkeyMap;
import com.steinbergfour.max.model.*;
import com.sun.javafx.collections.ImmutableObservableList;
import com.sun.source.tree.Tree;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ObservableValue;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;

public class Controller implements Initializable {
    @FXML
    private Button pausePlay;
    @FXML
    private Button go;
    @FXML
    private Button stop;
    @FXML
    private Canvas fft;
    @FXML
    private Pane canvasPane;
    @FXML
    private VBox vbox;
    @FXML
    private SplitPane mainPane;
    @FXML
    private TableView<Cue> cueTable;
    @FXML
    private TableColumn<Cue, String> name;
    @FXML
    private TableColumn<Cue, String> hotkey;
    @FXML
    private TableColumn<Cue, String> scene;
    @FXML
    private TableColumn<Cue, String> reminder;
    @FXML
    private TableColumn<Cue, String> group;
    @FXML
    private TreeView<String> detailView;
    @FXML
    private TreeView<TrackCell> queue;
    private ActionParams params;
    private Main main;
    private int whoami;
    private boolean paused = false;
    private Cue selection = null;

    public record TrackCell(Track track, boolean header, String title) {

    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        pausePlay.setText("Pause");

        fft.widthProperty().bind(canvasPane.widthProperty());
        fft.heightProperty().bind(canvasPane.heightProperty());

        fft.widthProperty().addListener(obs -> draw());
        fft.heightProperty().addListener(obs -> draw());

        name.setCellValueFactory(new Callback<TableColumn.CellDataFeatures<Cue, String>, ObservableValue<String>>() {
            @Override
            public ObservableValue<String> call(TableColumn.CellDataFeatures<Cue, String> cueStringCellDataFeatures) {
                return new SimpleStringProperty(cueStringCellDataFeatures.getValue().name());
            }
        });
        hotkey.setCellValueFactory(new Callback<TableColumn.CellDataFeatures<Cue, String>, ObservableValue<String>>() {
            @Override
            public ObservableValue<String> call(TableColumn.CellDataFeatures<Cue, String> cueStringCellDataFeatures) {
                return new SimpleStringProperty(HotkeyMap.formatHotkey(cueStringCellDataFeatures.getValue().hotkey()));
            }
        });
        scene.setCellValueFactory(new Callback<TableColumn.CellDataFeatures<Cue, String>, ObservableValue<String>>() {
            @Override
            public ObservableValue<String> call(TableColumn.CellDataFeatures<Cue, String> cueStringCellDataFeatures) {
                var note = cueStringCellDataFeatures.getValue().note();
                if (note == null) return new SimpleStringProperty("");
                if (note.line() != null && !note.line().isEmpty()) {
                    return new SimpleStringProperty(note.scene() + " " + note.line());
                }
                return new SimpleStringProperty(note.scene());
            }
        });
        reminder.setCellValueFactory(new Callback<TableColumn.CellDataFeatures<Cue, String>, ObservableValue<String>>() {
            @Override
            public ObservableValue<String> call(TableColumn.CellDataFeatures<Cue, String> cueStringCellDataFeatures) {
                var note = cueStringCellDataFeatures.getValue().note();
                if (note != null)
                    return new SimpleStringProperty(note.text());
                return new SimpleStringProperty("");
            }
        });
        group.setCellValueFactory(new Callback<TableColumn.CellDataFeatures<Cue, String>, ObservableValue<String>>() {
            @Override
            public ObservableValue<String> call(TableColumn.CellDataFeatures<Cue, String> cueStringCellDataFeatures) {
                return new SimpleStringProperty(cueStringCellDataFeatures.getValue().group());
            }
        });

        go.setOnAction(this::go);
        stop.setOnAction(this::stop);
        pausePlay.setOnAction(this::pausePlay);

        cueTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                this.select(newSelection);
            } else {
                this.clearSelection();
            }
        });

        queue.setCellFactory(_ -> new ProgressBarCell(this));
    }

    private void clearSelection() {
        // clear tree view
        detailView.setRoot(null);
        this.selection = null;
    }

    private void select(Cue newSelection) {
        this.selection = newSelection;
        // update tree view
        TreeItem<String> newRoot = new TreeItem<>(newSelection.name());
        var id = new TreeItem<>("ID");
        id.getChildren().add(new TreeItem<>(newSelection.id()));

        var group = new TreeItem<>("Group " + newSelection.group());

        if (this.main != null && newSelection.group() != null) {
            Show show = this.main.getShow();
            GroupSpec g = show.groups().get(newSelection.group());

            if (g != null) {
                var policy = new TreeItem<>(String.format("%s [%.2f %s]", g.policy(), g.duration() != null ? g.duration() : 0, g.curve()));
                group.getChildren().add(policy);
            }
        }

        var number = new TreeItem<>("Number");
        number.getChildren().add(new TreeItem<>(newSelection.number()));
        var hotkey = new TreeItem<>("Hotkey");
        hotkey.getChildren().add(new TreeItem<>(HotkeyMap.formatHotkey(newSelection.hotkey())));
        newRoot.getChildren().add(id);
        newRoot.getChildren().add(number);
        newRoot.getChildren().add(group);
        newRoot.getChildren().add(hotkey);

        if (newSelection instanceof ActionCue actionCue) {
            var action = new TreeItem<>("Action");
            var targets = new TreeItem<>("Targets");
            var params = new TreeItem<>("Parametres");
            action.getChildren().add(new TreeItem<>(actionCue.action().name()));
            for (var target : actionCue.targets()) {
                targets.getChildren().add(new TreeItem<>(target));
            }
            if (actionCue.params() != null) params.getChildren().add(new TreeItem<>(
                    actionCue.params().stringify()
            ));
            newRoot.getChildren().add(action);
            newRoot.getChildren().add(targets);
            if (actionCue.params() != null) newRoot.getChildren().add(params);
            // action, targets, params
        } else if (newSelection instanceof AudioCue audioCue) {
            var mode = new TreeItem<>("Mode");
            var output = new TreeItem<>("Output");
            var filters = new TreeItem<>("Filters");
            var tracks = new TreeItem<>("Tracks");

            mode.getChildren().add(new TreeItem<>(audioCue.mode().name()));
            output.getChildren().add(new TreeItem<>(audioCue.output()));
            if (audioCue.filters() != null) for (var filter : audioCue.filters()) {
                filters.getChildren().add(new TreeItem<>(filter.toString()));
            }
            if (audioCue.tracks() != null) for (var track : audioCue.tracks()) {
                var tr = new TreeItem<>(track.toString());
                if (track.filters() != null) for (var filter : track.filters()) {
                    tr.getChildren().add(new TreeItem<>(filter.toString()));
                }
                tracks.getChildren().add(tr);
            }
            // mode, output, filters, tracks
            newRoot.getChildren().add(mode);
            newRoot.getChildren().add(output);
            if (audioCue.filters() != null) newRoot.getChildren().add(filters);
            if (audioCue.tracks() != null) newRoot.getChildren().add(tracks);
        }

        detailView.setRoot(newRoot);
        newRoot.setExpanded(true);
    }

    private void pausePlay(ActionEvent actionEvent) {
        this.paused = !this.paused;
        this.sendBasicCommand(
                this.paused ? ControllerEvent.PAUSE : ControllerEvent.PLAY
        );
        this.pausePlay.setText(
                this.paused ? "Play" : "Pause"
        );
    }

    private void stop(ActionEvent actionEvent) {
        this.sendBasicCommand(ControllerEvent.STOP);
    }

    private void go(ActionEvent actionEvent) {
        this.sendBasicCommand(ControllerEvent.GO);
    }

    private void sendBasicCommand(ControllerEvent c) {
        this.main.getControllerCommunication().publish(
                c,
                null,
                this.whoami
        );
    }

    public void draw() {
        GraphicsContext gc = fft.getGraphicsContext2D();
        gc.clearRect(0, 0, fft.getWidth(), fft.getHeight());
        System.out.println("draw"); // todo: levels
    }

    private void updateData(List<Cue> cues) {
        cueTable.getItems().setAll(cues);
    }

    @SuppressWarnings("unchecked")
    public void receive(ControllerEvent event, Object[] data) {
        switch (event) {
            case CUE_DATA:
                var d = (List<Cue>) data[0];
                this.updateData(d);
                break;
        }
    }

    public void setup(Main main) {
        this.main = main;
        this.whoami = this.main.getControllerCommunication().subscribe(this::receive);
        this.main.getCueRunner().getQueue().bindModification(this::updateQueue);
    }

    @SuppressWarnings("unchecked")
    private void updateQueue() {
        Platform.runLater(() -> {
            var queue = new TreeItem<>(new TrackCell(null, true, "Queue"));
            for (var item : this.getMain().getCueRunner().getQueue().getQueue()) {
                var treeItem = new TreeItem<>(new TrackCell(item, false, ""));
                queue.getChildren().add(treeItem);
            }
            var nowPlaying = new TreeItem<>(new TrackCell(null, true, "Now Playing"));
            for (var item : this.getMain().getCueRunner().getQueue().getPlayImmediately()) {
                var treeItem = new TreeItem<>(new TrackCell(item, false, ""));
                nowPlaying.getChildren().add(treeItem);
            }
            var combine = new TreeItem<>(new TrackCell(null, true, "Playing"));
            combine.setExpanded(true);
            nowPlaying.setExpanded(true);
            queue.setExpanded(true);
            combine.getChildren().addAll(queue, nowPlaying);
            this.queue.setRoot(combine);
        });
    }

    public Cue getSelection() {
        return this.selection;
    }

    public Main getMain() {
        return this.main;
    }
}
