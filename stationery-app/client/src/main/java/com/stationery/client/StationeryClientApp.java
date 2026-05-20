package com.stationery.client;

import javafx.application.Application;
import javafx.stage.Stage;
import com.stationery.client.ui.MainWindow;
import com.stationery.client.network.ServerConnection;

/**
 * Точка входа JavaFX приложения - клиент магазина канцтоваров.
 */
public class StationeryClientApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        ServerConnection serverConnection = new ServerConnection("localhost", 9090);
        MainWindow mainWindow = new MainWindow(primaryStage, serverConnection);
        mainWindow.show();
    }

    @Override
    public void stop() throws Exception {
        super.stop();
        System.exit(0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
