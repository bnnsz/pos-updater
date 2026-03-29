package com.bizstudio;

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;

public class Application extends javafx.application.Application {


    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(Application.class.getResource("updater-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 671, 147);
        stage.setTitle("Software Update");
        stage.setScene(scene);
        stage.getIcons().add(new Image("/icon.png"));
        stage.setResizable(false);
        stage.setMaximized(false);
        stage.show();
        UpdaterController updaterController = fxmlLoader.getController();
        updaterController.mockUpdate();
    }

    public static void main(String[] args) {
        launch();
    }
}