package com.proyecto.servicio;

import com.proyecto.estructuras.ListaSimple;
import com.proyecto.estructuras.Nodo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Conexión a Oracle Cloud (Autonomous Database) con Wallet. Los datos de conexión
 * están en {@link ConexionOracle}.
 */
public class BaseDatos {

    private static final String SCRIPT = "/bd/stockstone.sql";

    private final ConexionOracle conexion;

    public BaseDatos() {
        conexion = new ConexionOracle();
    }

    public Connection conectar() throws SQLException {
        return conexion.conectar();
    }

    public String getUrl() {
        return conexion.getUrl();
    }

    /**
     * Prepara el esquema la primera vez: crea las tablas que falten (en Oracle cada CREATE
     * se confirma solo) y, si la tabla USUARIO está vacía, carga los datos de ejemplo
     * en una sola transacción.
     */
    public void inicializar() throws SQLException {
        ListaSimple<String> crear = new ListaSimple<>();
        ListaSimple<String> datos = new ListaSimple<>();
        Nodo<String> sentencia = leerScript().inicio;
        while (sentencia != null) {
            if (sentencia.dato.regionMatches(true, 0, "CREATE", 0, 6)) {
                crear.insertarFinal(sentencia.dato);
            } else {
                datos.insertarFinal(sentencia.dato);
            }
            sentencia = sentencia.siguiente;
        }
        try (Connection c = conectar()) {
            if (!existeTabla(c, "USUARIO")) {
                ejecutar(c, crear);
            }
            if (tablaVacia(c, "usuario")) {
                c.setAutoCommit(false);
                try {
                    ejecutar(c, datos);
                    c.commit();
                } catch (SQLException e) {
                    c.rollback();
                    throw e;
                }
            }
        }
    }

    private void ejecutar(Connection c, ListaSimple<String> sentencias) throws SQLException {
        try (Statement st = c.createStatement()) {
            Nodo<String> actual = sentencias.inicio;
            while (actual != null) {
                st.execute(actual.dato);
                actual = actual.siguiente;
            }
        }
    }

    private boolean tablaVacia(Connection c, String tabla) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabla)) {
            rs.next();
            return rs.getInt(1) == 0;
        }
    }

    private boolean existeTabla(Connection c, String tabla) throws SQLException {
        String esquema = c.getSchema();
        try (ResultSet rs = c.getMetaData().getTables(null, esquema, tabla, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    /** Separa el script en sentencias (terminan en ';'), sin comentarios ni COMMIT. */
    private ListaSimple<String> leerScript() {
        String texto;
        try (InputStream in = BaseDatos.class.getResourceAsStream(SCRIPT)) {
            if (in == null) {
                throw new IllegalStateException("No se encontró el script " + SCRIPT);
            }
            texto = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el script " + SCRIPT, e);
        }
        String limpio = "";
        String[] lineas = texto.split("\\R");
        int i = 0;
        while (i < lineas.length) {
            String l = lineas[i].strip();
            if (!l.isEmpty() && !l.startsWith("--")) {
                limpio = limpio + lineas[i] + "\n";
            }
            i++;
        }
        ListaSimple<String> sentencias = new ListaSimple<>();
        String[] partes = limpio.split(";");
        i = 0;
        while (i < partes.length) {
            String sentencia = partes[i].strip();
            if (!sentencia.isEmpty() && !sentencia.equalsIgnoreCase("COMMIT")) {
                sentencias.insertarFinal(sentencia);
            }
            i++;
        }
        return sentencias;
    }
}
