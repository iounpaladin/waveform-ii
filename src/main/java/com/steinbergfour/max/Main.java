package com.steinbergfour.max;

import atlantafx.base.theme.Dracula;
import atlantafx.base.theme.PrimerDark;
import com.steinbergfour.max.control.CueRunner;
import com.steinbergfour.max.model.Show;
import com.steinbergfour.max.production.ShowLoader;
import com.steinbergfour.max.production.ShowValidator;
import com.steinbergfour.max.production.ValidationException;
import com.steinbergfour.max.ui.Controller;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.Objects;

public class Main extends Application {
    private Controller controller;

    public static void main(String[] args) {
        Application.setUserAgentStylesheet(new Dracula().getUserAgentStylesheet());
        launch(args);
    }

    @Override
    public void start(Stage stage) throws Exception {
        Show show = ShowLoader.load(Path.of("data/sample.json"));

        try {
            ShowValidator.validate(show);
        } catch (ValidationException e) {
            System.out.println(e.getMessage());
            System.exit(1);
        }

        CueRunner cueRunner = new CueRunner();

        FXMLLoader  loader = new FXMLLoader();
        Parent root = loader.load(Objects.requireNonNull(getClass().getClassLoader().getResource("Main.fxml")).openStream());
        this.controller = loader.getController();

        Scene scene = new Scene(root);

        stage.setTitle(show.production().title());
        stage.setScene(scene);
        stage.show();

        this.controller.updateData(show.cues());
    }
}