package com.proyecto.servicio;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionOracle {

    public static final String RUTA_WALLET = "C:/wallet";
    public static final String ALIAS_TNS = "ptoo1iie2498qcju_high";
    public static final String USUARIO = "ADMIN";
    public static final String PASSWORD = "PasswordSegura676";
    // ==================================================================

    private final String rutaWallet;

    public ConexionOracle() {
        rutaWallet = new File(RUTA_WALLET.trim()).getAbsolutePath().replace('\\', '/');
        File tnsnames = new File(rutaWallet, "tnsnames.ora");
        if (!tnsnames.isFile()) {
            throw new IllegalStateException("No se encontró tnsnames.ora en la carpeta del Wallet: " + rutaWallet
                    + " (revisa RUTA_WALLET en ConexionOracle.java)");
        }
        try {
            Class.forName("oracle.jdbc.OracleDriver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("No se encontró el driver de Oracle (ojdbc11)", e);
        }
    }

    public Connection conectar() throws SQLException {
        return DriverManager.getConnection(getUrl(), USUARIO, PASSWORD);
    }

    public String getUrl() {
        return "jdbc:oracle:thin:@" + ALIAS_TNS + "?TNS_ADMIN=" + rutaWallet;
    }
}