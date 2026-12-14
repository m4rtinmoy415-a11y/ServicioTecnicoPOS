package org.ServicioTecnicoPOS.interfaz;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Locale;

public final class Vista {
    private Vista() { }

    public static String dinero(BigDecimal monto) {
        BigDecimal limpio = monto.stripTrailingZeros();
        return "USD " + limpio.setScale(Math.max(2, limpio.scale())).toPlainString();
    }

    public static BigDecimal importe(String texto) {
        try {
            return new BigDecimal(texto.trim().replace(',', '.'));
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException("Indica un importe numérico, por ejemplo 25,50.");
        }
    }

    public static String texto(String valor) {
        if (valor == null || valor.isBlank()) return "—";
        if ("EN_DIAGNOSTICO".equals(valor)) return "En diagnóstico";
        if ("EN_RESOLUCION".equals(valor)) return "En resolución";
        if ("ACTUALIZACION".equals(valor)) return "Actualización";
        if ("CONECTOR_USB".equals(valor)) return "Conector USB";
        String limpio = valor.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(limpio.charAt(0)) + limpio.substring(1);
    }

    public static boolean confirmar(Window ventana, String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensaje, ButtonType.OK, ButtonType.CANCEL);
        alerta.initOwner(ventana);
        alerta.setTitle(titulo);
        alerta.setHeaderText(titulo);
        ((javafx.scene.control.Button) alerta.getDialogPane().lookupButton(ButtonType.OK)).setText("Confirmar");
        ((javafx.scene.control.Button) alerta.getDialogPane().lookupButton(ButtonType.CANCEL)).setText("Cancelar");
        return alerta.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    public static String error(Throwable error) {
        if (error instanceof SQLException sql) {
            return switch (sql.getErrorCode()) {
                case 1 -> "Ya existe un registro con ese código. Utiliza un código único.";
                case 54, 30006 -> "Otra operación está usando esta orden. Inténtalo nuevamente.";
                case 8177 -> "Los datos cambiaron durante la operación. Recarga la tabla e inténtalo nuevamente.";
                case 1017 -> "Oracle rechazó las credenciales. Revisa las variables de ejecución.";
                case 17002, 12170, 12541 -> "No se pudo conectar con Oracle. Revisa la red, el servicio y el Wallet.";
                default -> "Oracle no pudo completar la operación (código " + sql.getErrorCode()
                        + "). Verifica la conexión y las restricciones de los datos.";
            };
        }
        return error.getMessage() == null ? "No se pudo completar la operación." : error.getMessage();
    }
}
