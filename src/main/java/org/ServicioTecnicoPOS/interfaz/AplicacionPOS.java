package org.ServicioTecnicoPOS.interfaz;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class AplicacionPOS extends Application {
    public static final String VISTAS = "/org/ServicioTecnicoPOS/vistas/";

    @Override
    public void start(Stage ventana) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(VISTAS + "principal.fxml"));
        ventana.setScene(new Scene(loader.load(), 1120, 760));
        ventana.setTitle("Servicio Técnico POS | Órdenes de servicio");
        ventana.setMinWidth(940);
        ventana.setMinHeight(650);
        ventana.setOnCloseRequest(evento -> {
            PrincipalController controlador = loader.getController();
            if (controlador.isOcupado()) evento.consume();
        });
        ventana.show();
    }
}
