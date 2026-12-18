package com.restaurant;

import com.restaurant.api.ApiServer;
import com.restaurant.config.Database;
import com.restaurant.ui.MainView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/**
 * Aplicación principal: JavaFX + servidor HTTP embebido + PostgreSQL.
 */
public class RestaurantApp extends Application {

    private ApiServer apiServer;

    @Override
    public void start(Stage stage) {
        try {
            Database.init();
            if (!Database.testConnection()) {
                showDbError();
            }
        } catch (Exception e) {
            showDbError();
            System.err.println("DB init: " + e.getMessage());
        }

        try {
            apiServer = new ApiServer();
            apiServer.start();
        } catch (Exception e) {
            System.err.println("No se pudo iniciar API: " + e.getMessage());
            new Alert(Alert.AlertType.WARNING,
                    "La interfaz desktop funcionará, pero el API HTTP no arrancó:\n" + e.getMessage(),
                    ButtonType.OK).show();
        }

        MainView mainView = new MainView();
        mainView.setStatus("API :8080  |  PostgreSQL  |  ESC/POS listo");

        Scene scene = new Scene(mainView.getRoot(), 1100, 720);
        stage.setTitle("Restaurant POS — JavaFX + Embedded Server");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> shutdown());
        stage.show();
    }

    private void showDbError() {
        new Alert(Alert.AlertType.ERROR,
                "No se pudo conectar a PostgreSQL.\n\n"
                        + "1. Crea la base con db/schema.sql\n"
                        + "2. Revisa application.properties (url, user, password)\n"
                        + "3. Asegúrate de que PostgreSQL esté en marcha\n\n"
                        + "La app puede abrir, pero las pantallas fallarán hasta resolver la DB.",
                ButtonType.OK).show();
    }

    private void shutdown() {
        try {
            if (apiServer != null)
                apiServer.stop();
        } catch (Exception ignored) {
        }
        Database.shutdown();
        Platform.exit();
    }

    public static void main(String[] args) {
        Application.launch(RestaurantApp.class, args);
    }
}
