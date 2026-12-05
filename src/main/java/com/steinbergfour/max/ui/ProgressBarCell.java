package com.steinbergfour.max.ui;
import com.steinbergfour.max.model.Track;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

public class ProgressBarCell extends TreeCell<Controller.TrackCell> {
    private final HBox container = new HBox(10);
    private final Label label = new Label();
    private final ProgressBar progressBar = new ProgressBar();
    private final Controller ctrl;

    public ProgressBarCell(Controller ctrl) {
        this.ctrl = ctrl;
        container.setAlignment(Pos.CENTER_LEFT);
        progressBar.setPrefWidth(120);
        HBox.setHgrow(label, Priority.ALWAYS);
        container.getChildren().addAll(label, progressBar);
    }

    @Override
    protected void updateItem(Controller.TrackCell item, boolean empty) {
        super.updateItem(item, empty);

        // Always unbind previous item to prevent memory leaks and visual glitches
        progressBar.progressProperty().unbind();
        label.textProperty().unbind();

        if (empty || item == null) {
            setText(null);
            setGraphic(null);
        } else {
            if (item.header()) {
                label.textProperty().bind(new SimpleStringProperty(item.title()));
                progressBar.setVisible(false);
            } else {
                label.textProperty().bind(new SimpleStringProperty((item.track().loop ? "@" : "") + item.track().file()));
                progressBar.progressProperty().bind(ctrl.getMain().getAudioEngine().getPercentProperty(item.track()));
                progressBar.setVisible(true);
            }
            setGraphic(container);
        }
    }
}
