package com.proyecto.servicio;

import com.proyecto.estructuras.ListaSimple;
import com.proyecto.estructuras.Nodo;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Conexión a Oracle. Lee la URL, el usuario y la contraseña de bd.properties
 * (src/main/resources). Cada uno se puede cambiar sin tocar el archivo con las
 * variables de entorno STOCKSTONE_BD_URL, STOCKSTONE_BD_USUARIO y STOCKSTONE_BD_PASSWORD.
 */
public class BaseDatos {

    private static final String SCRIPT = "/bd/stockstone.sql";

    private final String url;
    private final String usuario;
    private final String password;

    public BaseDatos() {
        Properties props = new Properties();
        try (InputStream in = BaseDatos.class.getResourceAsStream("/bd.properties")) {
            if (in != null) {
                props.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer bd.properties", e);
        }
        url = valor("STOCKSTONE_BD_URL", props.getProperty("bd.url"));
        usuario = valor("STOCKSTONE_BD_USUARIO", props.getProperty("bd.usuario"));
        password = valor("STOCKSTONE_BD_PASSWORD", props.getProperty("bd.password"));
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("Falta bd.url en bd.properties");
        }
        // En Tomcat el driver vive en WEB-INF/lib y DriverManager no lo descubre solo: hay que cargarlo.
        if (url.startsWith("jdbc:oracle:")) {
            try {
                Class.forName("oracle.jdbc.OracleDriver");
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("No se encontró el driver de Oracle (ojdbc11)", e);
            }
        }
    }

    public Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, usuario, password);
    }

    public String getUrl() {
        return url;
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

    private static String valor(String variable, String porDefecto) {
        String env = System.getenv(variable);
        return env != null && !env.isBlank() ? env : porDefecto;
    }
}
