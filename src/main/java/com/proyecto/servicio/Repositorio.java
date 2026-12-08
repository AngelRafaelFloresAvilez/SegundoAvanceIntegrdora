package com.proyecto.servicio;

import com.proyecto.estructuras.ColaAlertas;
import com.proyecto.estructuras.ListaSimple;
import com.proyecto.estructuras.Nodo;
import com.proyecto.estructuras.Pila;
import com.proyecto.modelo.Alerta;
import com.proyecto.modelo.DetalleVenta;
import com.proyecto.modelo.Insumo;
import com.proyecto.modelo.MateriaPrima;
import com.proyecto.modelo.Movimiento;
import com.proyecto.modelo.Pulsera;
import com.proyecto.modelo.Usuario;
import com.proyecto.modelo.Venta;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Lectura y escritura de las tablas de Oracle con JDBC.
 * Las lecturas llenan directamente las estructuras de datos de {@link Almacen}
 * (ListaSimple, Pila y ColaAlertas) en el mismo orden en que el sistema las arma.
 */
public class Repositorio {

    // ---------------------------------------------------------------- lecturas

    public void cargarUsuarios(Connection c, ListaSimple<Usuario> usuarios) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, nombre, correo, password, rol FROM usuario ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String guardada = rs.getString(4);
                if (!Contrasenas.estaCifrada(guardada)) {
                    // Base de datos creada antes del cifrado: se cifra la contraseña una sola vez
                    guardada = Contrasenas.cifrar(guardada);
                    try (PreparedStatement up = c.prepareStatement("UPDATE usuario SET password = ? WHERE id = ?")) {
                        up.setString(1, guardada);
                        up.setString(2, rs.getString(1));
                        up.executeUpdate();
                    }
                }
                usuarios.insertarFinal(new Usuario(rs.getString(1), rs.getString(2), rs.getString(3),
                        guardada, rs.getString(5)));
            }
        }
    }

    public void cargarMateriales(Connection c, ListaSimple<MateriaPrima> materiales) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, nombre, categoria, cantidad_disponible, unidad_medida, stock_minimo "
                        + "FROM materia_prima ORDER BY orden");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MateriaPrima m = new MateriaPrima();
                m.setId(rs.getString(1));
                m.setNombre(rs.getString(2));
                m.setCategoria(rs.getString(3));
                m.setCantidadDisponible(rs.getDouble(4));
                m.setUnidadMedida(rs.getString(5));
                m.setStockMinimo(rs.getDouble(6));
                materiales.insertarFinal(m);
            }
        }
    }

    /** Las pulseras se insertan al inicio (igual que al darlas de alta), así la más nueva queda primero. */
    public void cargarPulseras(Connection c, ListaSimple<Pulsera> pulseras) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT codigo, nombre, tipo_piedra, diseno, talla, descripcion, precio_venta, stock_actual, stock_minimo "
                        + "FROM pulsera ORDER BY orden");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Pulsera p = new Pulsera();
                p.setCodigo(rs.getString(1));
                p.setNombre(rs.getString(2));
                p.setTipoPiedra(rs.getString(3));
                p.setDiseno(texto(rs.getString(4)));
                p.setTalla(rs.getString(5));
                p.setDescripcion(texto(rs.getString(6)));
                p.setPrecioVenta(rs.getDouble(7));
                p.setStockActual(rs.getInt(8));
                p.setStockMinimo(rs.getInt(9));
                pulseras.insertarInicio(p);
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id_material, cantidad FROM receta WHERE codigo_pulsera = ? ORDER BY renglon")) {
            Nodo<Pulsera> actual = pulseras.inicio;
            while (actual != null) {
                ps.setString(1, actual.dato.getCodigo());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        actual.dato.agregarInsumo(rs.getString(1), rs.getDouble(2));
                    }
                }
                actual = actual.siguiente;
            }
        }
    }

    /** Las ventas se apilan de la más antigua a la más reciente: la última venta queda en la cima. */
    public int cargarVentas(Connection c, Pila<Venta> ventas) throws SQLException {
        int ultimoNumero = 0;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, fecha, metodo_pago, usuario_id FROM venta ORDER BY fecha, id");
             PreparedStatement psDetalle = c.prepareStatement(
                "SELECT codigo_pulsera, nombre_pulsera, tipo_piedra, cantidad, precio_unitario "
                        + "FROM detalle_venta WHERE venta_id = ? ORDER BY renglon");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String id = rs.getString(1);
                ListaSimple<DetalleVenta> detalles = new ListaSimple<>();
                psDetalle.setString(1, id);
                try (ResultSet rd = psDetalle.executeQuery()) {
                    while (rd.next()) {
                        detalles.insertarFinal(new DetalleVenta(rd.getString(1), rd.getString(2), rd.getString(3),
                                rd.getInt(4), rd.getDouble(5)));
                    }
                }
                ventas.push(new Venta(id, rs.getTimestamp(2).toLocalDateTime(), detalles, rs.getString(3), rs.getString(4)));
                int numero = numeroVenta(id);
                if (numero > ultimoNumero) {
                    ultimoNumero = numero;
                }
            }
        }
        return ultimoNumero;
    }

    /** La bitácora se apila en orden de registro: el movimiento más reciente queda en la cima. */
    public void cargarMovimientos(Connection c, Pila<Movimiento> bitacora) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT fecha, tipo, categoria, referencia, detalle, cantidad, usuario FROM movimiento ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                bitacora.push(new Movimiento(rs.getTimestamp(1).toLocalDateTime(), rs.getString(2), rs.getString(3),
                        rs.getString(4), texto(rs.getString(5)), rs.getDouble(6), rs.getString(7)));
            }
        }
    }

    /** Las alertas se encolan según su posición guardada, así se respeta el orden de llegada. */
    public void cargarAlertas(Connection c, ColaAlertas alertas) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT tipo, id_elemento, nombre, actual, minimo FROM alerta ORDER BY posicion");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                alertas.encolar(new Alerta(rs.getString(1), rs.getString(2), rs.getString(3),
                        rs.getDouble(4), rs.getDouble(5)));
            }
        }
    }

    // ---------------------------------------------------------------- escrituras

    public void insertarPulsera(Connection c, Pulsera p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO pulsera (codigo, orden, nombre, tipo_piedra, diseno, talla, descripcion, "
                        + "precio_venta, stock_actual, stock_minimo) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, p.getCodigo());
            ps.setLong(2, siguiente(c, "pulsera", "orden"));
            ps.setString(3, p.getNombre());
            ps.setString(4, p.getTipoPiedra());
            ps.setString(5, p.getDiseno());
            ps.setString(6, p.getTalla());
            ps.setString(7, p.getDescripcion());
            ps.setDouble(8, p.getPrecioVenta());
            ps.setInt(9, p.getStockActual());
            ps.setInt(10, p.getStockMinimo());
            ps.executeUpdate();
        }
        guardarReceta(c, p);
    }

    public void actualizarPulsera(Connection c, Pulsera p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE pulsera SET nombre = ?, tipo_piedra = ?, diseno = ?, talla = ?, descripcion = ?, "
                        + "precio_venta = ?, stock_actual = ?, stock_minimo = ? WHERE codigo = ?")) {
            ps.setString(1, p.getNombre());
            ps.setString(2, p.getTipoPiedra());
            ps.setString(3, p.getDiseno());
            ps.setString(4, p.getTalla());
            ps.setString(5, p.getDescripcion());
            ps.setDouble(6, p.getPrecioVenta());
            ps.setInt(7, p.getStockActual());
            ps.setInt(8, p.getStockMinimo());
            ps.setString(9, p.getCodigo());
            ps.executeUpdate();
        }
        guardarReceta(c, p);
    }

    public void actualizarStockPulsera(Connection c, Pulsera p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE pulsera SET stock_actual = ? WHERE codigo = ?")) {
            ps.setInt(1, p.getStockActual());
            ps.setString(2, p.getCodigo());
            ps.executeUpdate();
        }
    }

    public void eliminarPulsera(Connection c, String codigo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM pulsera WHERE codigo = ?")) {
            ps.setString(1, codigo);
            ps.executeUpdate();
        }
    }

    private void guardarReceta(Connection c, Pulsera p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM receta WHERE codigo_pulsera = ?")) {
            ps.setString(1, p.getCodigo());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO receta (codigo_pulsera, renglon, id_material, cantidad) VALUES (?, ?, ?, ?)")) {
            int renglon = 1;
            Nodo<Insumo> actual = p.getReceta().inicio;
            while (actual != null) {
                ps.setString(1, p.getCodigo());
                ps.setInt(2, renglon);
                ps.setString(3, actual.dato.getIdMaterial());
                ps.setDouble(4, actual.dato.getCantidadRequerida());
                ps.executeUpdate();
                renglon++;
                actual = actual.siguiente;
            }
        }
    }

    public void insertarMaterial(Connection c, MateriaPrima m) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO materia_prima (id, orden, nombre, categoria, cantidad_disponible, unidad_medida, stock_minimo) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, m.getId());
            ps.setLong(2, siguiente(c, "materia_prima", "orden"));
            ps.setString(3, m.getNombre());
            ps.setString(4, m.getCategoria());
            ps.setDouble(5, m.getCantidadDisponible());
            ps.setString(6, m.getUnidadMedida());
            ps.setDouble(7, m.getStockMinimo());
            ps.executeUpdate();
        }
    }

    public void actualizarMaterial(Connection c, MateriaPrima m) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE materia_prima SET nombre = ?, categoria = ?, cantidad_disponible = ?, unidad_medida = ?, "
                        + "stock_minimo = ? WHERE id = ?")) {
            ps.setString(1, m.getNombre());
            ps.setString(2, m.getCategoria());
            ps.setDouble(3, m.getCantidadDisponible());
            ps.setString(4, m.getUnidadMedida());
            ps.setDouble(5, m.getStockMinimo());
            ps.setString(6, m.getId());
            ps.executeUpdate();
        }
    }

    public void eliminarMaterial(Connection c, String id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM materia_prima WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    public void insertarVenta(Connection c, Venta v) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO venta (id, fecha, metodo_pago, usuario_id) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, v.getId());
            ps.setTimestamp(2, Timestamp.valueOf(v.getFecha()));
            ps.setString(3, v.getMetodoPago());
            ps.setString(4, v.getVendedorId());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO detalle_venta (venta_id, renglon, codigo_pulsera, nombre_pulsera, tipo_piedra, cantidad, "
                        + "precio_unitario) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            int renglon = 1;
            Nodo<DetalleVenta> actual = v.getDetalles().inicio;
            while (actual != null) {
                DetalleVenta d = actual.dato;
                ps.setString(1, v.getId());
                ps.setInt(2, renglon);
                ps.setString(3, d.getCodigoPulsera());
                ps.setString(4, d.getNombrePulsera());
                ps.setString(5, d.getTipoPiedra());
                ps.setInt(6, d.getCantidad());
                ps.setDouble(7, d.getPrecioUnitario());
                ps.executeUpdate();
                renglon++;
                actual = actual.siguiente;
            }
        }
    }

    public void insertarMovimiento(Connection c, Movimiento m) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO movimiento (id, fecha, tipo, categoria, referencia, detalle, cantidad, usuario) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, siguiente(c, "movimiento", "id"));
            ps.setTimestamp(2, Timestamp.valueOf(m.getFecha()));
            ps.setString(3, m.getTipo());
            ps.setString(4, m.getCategoria());
            ps.setString(5, m.getReferencia());
            ps.setString(6, m.getDetalle());
            ps.setDouble(7, m.getCantidad());
            ps.setString(8, m.getUsuario());
            ps.executeUpdate();
        }
    }

    /** Reescribe la tabla ALERTA con el contenido actual de la cola, del frente al final. */
    public void guardarAlertas(Connection c, ColaAlertas alertas) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM alerta")) {
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO alerta (tipo, id_elemento, posicion, nombre, actual, minimo) VALUES (?, ?, ?, ?, ?, ?)")) {
            Object[] cola = alertas.listar();
            int i = 0;
            while (i < cola.length) {
                Alerta a = (Alerta) cola[i];
                ps.setString(1, a.getTipo());
                ps.setString(2, a.getId());
                ps.setInt(3, i + 1);
                ps.setString(4, a.getNombre());
                ps.setDouble(5, a.getActual());
                ps.setDouble(6, a.getMinimo());
                ps.executeUpdate();
                i++;
            }
        }
    }

    /** Siguiente número libre de una columna numérica (ORDEN de catálogos, ID de movimientos). */
    private long siguiente(Connection c, String tabla, String columna) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT NVL(MAX(" + columna + "), 0) + 1 FROM " + tabla);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private int numeroVenta(String id) {
        try {
            return Integer.parseInt(id.substring(id.indexOf('-') + 1));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private String texto(String valor) {
        if (valor == null) {
            return "";
        }
        return valor;
    }
}
