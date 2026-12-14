package org.ServicioTecnicoPOS.persistencia;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class ConexionOracle {

    public static Connection obtenerConexion() throws SQLException {
        String usuario = leerVariable("ORACLE_USER").trim();
        String contrasena = leerVariable("ORACLE_PASSWORD");
        String servicio = leerVariable("ORACLE_SERVICE").trim();
        File carpetaWallet = new File(leerVariable("ORACLE_WALLET"));

        if (!carpetaWallet.isDirectory()
                || !new File(carpetaWallet, "tnsnames.ora").isFile()
                || !new File(carpetaWallet, "cwallet.sso").isFile()) {
            throw new IllegalStateException(
                    "ORACLE_WALLET debe indicar la carpeta descomprimida del Wallet "
                            + "con tnsnames.ora y cwallet.sso.");
        }

        Properties propiedades = new Properties();
        propiedades.setProperty("user", usuario);
        propiedades.setProperty("password", contrasena);
        propiedades.setProperty("oracle.net.tns_admin", carpetaWallet.getAbsolutePath());
        propiedades.setProperty(
                "oracle.net.wallet_location",
                "(SOURCE=(METHOD=FILE)(METHOD_DATA=(DIRECTORY="
                        + carpetaWallet.getAbsolutePath() + ")))"
        );
        propiedades.setProperty("oracle.net.ssl_server_dn_match", "true");

        String url = "jdbc:oracle:thin:@" + servicio;
        return DriverManager.getConnection(url, propiedades);
    }

    private static String leerVariable(String nombre) {
        String valor = System.getenv(nombre);

        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalStateException(
                    "Debes configurar la variable de entorno " + nombre + ".");
        }

        return valor;
    }
}
