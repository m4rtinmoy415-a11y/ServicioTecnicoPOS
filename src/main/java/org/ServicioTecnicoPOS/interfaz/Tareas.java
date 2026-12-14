package org.ServicioTecnicoPOS.interfaz;

import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class Tareas {
    private Tareas() { }

    // Solo la consulta corre en segundo plano; los controles se actualizan en JavaFX.
    public static <T> void ejecutar(Node contenido, Label mensaje, ProgressIndicator progreso,
                                   String aviso, Callable<T> operacion, Consumer<T> alTerminar) {
        contenido.setDisable(true);
        mensaje.setText(aviso);
        mensaje.getStyleClass().remove("error");
        progreso.setVisible(true);
        Task<T> tarea = new Task<>() {
            @Override
            protected T call() throws Exception {
                return operacion.call();
            }
        };
        tarea.setOnSucceeded(evento -> {
            contenido.setDisable(false);
            progreso.setVisible(false);
            mensaje.setText("Operación completada.");
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(evento -> {
            contenido.setDisable(false);
            progreso.setVisible(false);
            mensaje.getStyleClass().add("error");
            mensaje.setText(Vista.error(tarea.getException()));
        });
        Thread hilo = new Thread(tarea, "oracle-pos");
        // Las escrituras terminan aunque se cierre accidentalmente otra ventana.
        hilo.setDaemon(false);
        hilo.start();
    }
}
