package com.steinbergfour.max;

import atlantafx.base.theme.Dracula;
import com.steinbergfour.max.audio.engine.AudioEngine;
import com.steinbergfour.max.communication.OmnidirectionalPubSub;
import com.steinbergfour.max.control.ControllerEvent;
import com.steinbergfour.max.control.CueRunner;
import com.steinbergfour.max.control.HotkeyMap;
import com.steinbergfour.max.model.Show;
import com.steinbergfour.max.production.ShowLoader;
import com.steinbergfour.max.production.ShowValidator;
import com.steinbergfour.max.production.ValidationException;
import com.steinbergfour.max.ui.Controller;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.Objects;

public class Main extends Application {
    private Controller controller;
    private Show show;
    private CueRunner cueRunner;
    private HotkeyMap mapper;
    private OmnidirectionalPubSub<ControllerEvent> controllerCommunication;
    private int whoami;
    private AudioEngine engine;

    public static void main(String[] args) {
        Application.setUserAgentStylesheet(new Dracula().getUserAgentStylesheet());
        launch(args);
    }

    @Override
    public void start(Stage stage) throws Exception {
        this.show = ShowLoader.load(Path.of("maan/maan.json"));

        try {
            ShowValidator.validate(this.show);
        } catch (ValidationException e) {
            System.out.println(e.getMessage());
            System.exit(1);
        }

        this.engine = new AudioEngine(this.show, this);
        this.cueRunner = CueRunner.of(show, this);
        this.engine.setup();
        this.mapper = HotkeyMap.of(show, this.cueRunner);

        FXMLLoader loader = new FXMLLoader();
        Parent root = loader.load(Objects.requireNonNull(getClass().getClassLoader().getResource("Main.fxml")).openStream());
        this.controller = loader.getController();

        Scene scene = new Scene(root);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, this.mapper::process);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, this.mapper::process);

        stage.setTitle(show.production().title());
        stage.setScene(scene);
        stage.show();

        this.controllerCommunication = new OmnidirectionalPubSub<>();
        this.controller.setup(this);
        this.whoami = this.controllerCommunication.subscribe(this::receiveFromController);

        this.sendToController(
                ControllerEvent.CUE_DATA,
                new Object[]{this.show.cues()}
        );

        stage.setOnCloseRequest((event -> {
            this.engine.scheduler.shutdown();
        }));
    }

    public void sendToController(ControllerEvent event, Object[] data) {
        this.controllerCommunication.publish(event, data, this.whoami);
    }

    public void receiveFromController(ControllerEvent event, Object[] data) {
//        System.out.println(event);
        this.cueRunner.acceptControl(event);
    }

    public Show getShow() {
        return this.show;
    }

    public Controller getController() {
        return this.controller;
    }

    public OmnidirectionalPubSub<ControllerEvent> getControllerCommunication() {
        return this.controllerCommunication;
    }

    public CueRunner getCueRunner() {
        return this.cueRunner;
    }

    public AudioEngine getAudioEngine() {
        return this.engine;
    }
}