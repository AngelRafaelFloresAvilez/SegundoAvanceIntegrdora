package com.proyecto.servicio;

import com.proyecto.estructuras.ColaAlertas;
import com.proyecto.estructuras.ListaSimple;
import com.proyecto.estructuras.Nodo;
import com.proyecto.estructuras.Pila;
import com.proyecto.modelo.Alerta;
import com.proyecto.modelo.DetalleVenta;
import com.proyecto.modelo.FilaReporte;
import com.proyecto.modelo.Insumo;
import com.proyecto.modelo.MateriaPrima;
import com.proyecto.modelo.Movimiento;
import com.proyecto.modelo.Pulsera;
import com.proyecto.modelo.Usuario;
import com.proyecto.modelo.Venta;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Almacen {

    private String[] tallas = {"S", "M", "L", "Ajustable"};
    private String[] disenos = {"Clásico", "Trenzado", "Con dije"};
    private String[] categorias = {"Piedra/Cuenta", "Hilo/Elástico", "Dije/Herraje", "Empaque"};
    private String[] unidades = {"piezas", "gramos", "metros"};
    private String[] metodosPago = {"Efectivo", "Tarjeta", "Transferencia"};

    private ListaSimple<Usuario> usuarios = new ListaSimple<>();
    private ListaSimple<Pulsera> pulseras = new ListaSimple<>();
    private ListaSimple<MateriaPrima> materiales = new ListaSimple<>();
    private Pila<Venta> ventas = new Pila<>();
    private Pila<Movimiento> bitacora = new Pila<>();
    private ColaAlertas alertas = new ColaAlertas();
    private Algoritmos algoritmos = new Algoritmos();
    private int contadorVentas = 0;

    // Límites de captura (coinciden con el tamaño de las columnas en Oracle)
    private static final int MAX_PIEZAS = 1000000;
    private static final int MAX_PRODUCCION = 10000;
    private static final double MAX_PRECIO = 1000000;
    private static final double MAX_CANTIDAD_MATERIAL = 10000000;
    private static final double MAX_CANTIDAD_RECETA = 100000;
    private static final int MAX_RENGLONES_VENTA = 20;

    private BaseDatos bd = new BaseDatos();
    private Repositorio repo = new Repositorio();
    // Movimientos de bitácora de la operación en curso que todavía no se guardan en Oracle
    private ListaSimple<Movimiento> movimientosPendientes = new ListaSimple<>();

    public Almacen() {
        // Una sola conexión para preparar el esquema y cargar los datos al arrancar
        try (Connection c = bd.conectar()) {
            bd.inicializar(c);
            cargar(c);
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo conectar a la base de datos Oracle (" + bd.getUrl()
                    + "): " + e.getMessage(), e);
        }
    }

    /** Vuelve a cargar todo desde Oracle con una conexión nueva (se usa después de un error). */
    private void cargar() throws SQLException {
        try (Connection c = bd.conectar()) {
            cargar(c);
        }
    }

    /**
     * Llena las estructuras de datos con lo que hay en Oracle:
     * catálogos en las ListaSimple, ventas y bitácora en las Pila y alertas en la ColaAlertas.
     * Lee y guarda la cola de alertas con la misma conexión; no la cierra.
     */
    private void cargar(Connection c) throws SQLException {
        usuarios = new ListaSimple<>();
        pulseras = new ListaSimple<>();
        materiales = new ListaSimple<>();
        ventas = new Pila<>();
        bitacora = new Pila<>();
        alertas = new ColaAlertas();
        movimientosPendientes = new ListaSimple<>();
        c.setAutoCommit(false);
        try {
            repo.cargarUsuarios(c, usuarios);
            repo.cargarMateriales(c, materiales);
            repo.cargarPulseras(c, pulseras);
            contadorVentas = repo.cargarVentas(c, ventas);
            repo.cargarMovimientos(c, bitacora);
            repo.cargarAlertas(c, alertas);
            // Revisa existencias (por si alguien cambió datos directo en la BD) y guarda la cola resultante
            actualizarAlertas();
            guardarPendientes(c);
        } catch (SQLException e) {
            c.rollback();
            throw e;
        }
    }

    /** Abre una conexión con una transacción para guardar la operación en curso. */
    private Connection abrirTransaccion() throws NegocioException {
        try {
            Connection c = bd.conectar();
            c.setAutoCommit(false);
            return c;
        } catch (SQLException e) {
            throw falloBaseDatos(null, e);
        }
    }

    /**
     * Termina de guardar la operación: los movimientos nuevos de la bitácora y el estado de la
     * cola de alertas, y confirma la transacción (todo se guarda o no se guarda nada).
     */
    private void confirmar(Connection c) throws SQLException {
        guardarPendientes(c);
        c.close();
    }

    /** Guarda los movimientos pendientes y la cola de alertas, y hace commit sin cerrar la conexión. */
    private void guardarPendientes(Connection c) throws SQLException {
        Nodo<Movimiento> actual = movimientosPendientes.inicio;
        while (actual != null) {
            repo.insertarMovimiento(c, actual.dato);
            actual = actual.siguiente;
        }
        repo.guardarAlertas(c, alertas);
        c.commit();
        movimientosPendientes = new ListaSimple<>();
    }

    /** Deshace la transacción y vuelve a cargar las estructuras desde Oracle para no quedar desincronizado. */
    private NegocioException falloBaseDatos(Connection c, Exception error) {
        try {
            if (c != null) {
                c.rollback();
                c.close();
            }
        } catch (SQLException ignorada) {
            // la conexión ya no sirve; los datos se vuelven a leer abajo
        }
        try {
            cargar();
        } catch (SQLException ignorada) {
            // si la BD sigue sin responder, la siguiente operación mostrará el error
        }
        return new NegocioException("No se pudo guardar en la base de datos: " + error.getMessage());
    }

    public String[] getTallas() {
        return tallas;
    }

    public String[] getDisenos() {
        return disenos;
    }

    public String[] getCategorias() {
        return categorias;
    }

    public String[] getUnidades() {
        return unidades;
    }

    public String[] getMetodosPago() {
        return metodosPago;
    }

    public Usuario autenticar(String correo, String password) {
        Nodo<Usuario> actual = usuarios.inicio;
        while (actual != null) {
            Usuario u = actual.dato;
            if (u.getCorreo().equalsIgnoreCase(correo) && Contrasenas.verificar(password, u.getPassword())) {
                return u;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    public Object[] pulserasDisponibles() {
        ListaSimple<Pulsera> resultado = new ListaSimple<>();
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            if (actual.dato.getStockActual() > 0) {
                resultado.insertarFinal(actual.dato);
            }
            actual = actual.siguiente;
        }
        return resultado.aArreglo();
    }

    public Object[] recientes(int limite) {
        return pulseras.aArreglo(limite);
    }

    public Object[] piedras() {
        ListaSimple<String> resultado = new ListaSimple<>();
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            if (!resultado.buscar(actual.dato.getTipoPiedra())) {
                resultado.insertarFinal(actual.dato.getTipoPiedra());
            }
            actual = actual.siguiente;
        }
        return resultado.aArreglo();
    }

    public Pulsera[] filtrarPulseras(String texto, String piedra, String talla, String estado, String orden) {
        String q = minusculas(texto);
        ListaSimple<Pulsera> resultado = new ListaSimple<>();
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            Pulsera p = actual.dato;
            boolean coincideTexto = q.isEmpty()
                    || p.getCodigo().toLowerCase().contains(q)
                    || p.getNombre().toLowerCase().contains(q)
                    || p.getTipoPiedra().toLowerCase().contains(q)
                    || p.getDiseno().toLowerCase().contains(q);
            boolean coincidePiedra = vacio(piedra) || p.getTipoPiedra().equals(piedra);
            boolean coincideTalla = vacio(talla) || p.getTalla().equals(talla);
            boolean coincideEstado = vacio(estado) || p.getEstado().equals(estado);
            if (coincideTexto && coincidePiedra && coincideTalla && coincideEstado) {
                resultado.insertarFinal(p);
            }
            actual = actual.siguiente;
        }
        Pulsera[] arreglo = convertirPulseras(resultado);
        algoritmos.ordenarPulseras(arreglo, orden);
        return arreglo;
    }

    public Pulsera buscarPulseraBinaria(String codigo) {
        Pulsera[] arreglo = convertirPulseras(pulseras);
        algoritmos.ordenarPulseras(arreglo, "codigo");
        int posicion = algoritmos.busquedaBinaria(arreglo, codigo);
        if (posicion == -1) {
            return null;
        }
        return arreglo[posicion];
    }

    public Pulsera buscarPulsera(String codigo) {
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            if (actual.dato.getCodigo().equals(codigo)) {
                return actual.dato;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    public synchronized void crearPulsera(Pulsera nueva, Usuario usuario) throws NegocioException {
        validarPulsera(nueva);
        if (nueva.getStockActual() < 0) {
            throw new NegocioException("Las existencias iniciales no pueden ser negativas");
        }
        if (nueva.getStockActual() > MAX_PIEZAS) {
            throw new NegocioException("Las existencias iniciales no pueden pasar de " + MAX_PIEZAS + " piezas");
        }
        validarClave(nueva.getCodigo(), "código de la pulsera");
        validarNombrePulseraLibre(nueva.getNombre(), "");
        if (nueva.getCodigo().isEmpty()) {
            nueva.setCodigo(siguienteCodigoPulsera());
        } else if (buscarPulsera(nueva.getCodigo()) != null) {
            throw new NegocioException("Ya existe una pulsera con el código " + nueva.getCodigo());
        }
        pulseras.insertarInicio(nueva);
        if (nueva.getStockActual() > 0) {
            registrar("Entrada", "Pulsera", nueva.getCodigo(), "Alta con existencias iniciales", nueva.getStockActual(), usuario);
        }
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            repo.insertarPulsera(c, nueva);
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
    }

    public synchronized void actualizarPulsera(Pulsera datos, Usuario usuario) throws NegocioException {
        Pulsera p = buscarPulsera(datos.getCodigo());
        if (p == null) {
            throw new NegocioException("La pulsera no existe");
        }
        validarPulsera(datos);
        validarNombrePulseraLibre(datos.getNombre(), p.getCodigo());
        p.setNombre(datos.getNombre());
        p.setTipoPiedra(datos.getTipoPiedra());
        p.setDiseno(datos.getDiseno());
        p.setTalla(datos.getTalla());
        p.setDescripcion(datos.getDescripcion());
        p.setPrecioVenta(datos.getPrecioVenta());
        p.setStockMinimo(datos.getStockMinimo());
        p.setReceta(datos.getReceta());
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            repo.actualizarPulsera(c, p);
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
    }

    public synchronized void eliminarPulsera(String codigo, Usuario usuario) throws NegocioException {
        Pulsera p = buscarPulsera(codigo);
        if (p == null) {
            throw new NegocioException("La pulsera no existe");
        }
        if (p.getStockActual() > 0) {
            throw new NegocioException("No se puede eliminar " + p.getNombre() + ": todavía tiene " + p.getStockActual()
                    + " pieza(s) en stock. Véndelas antes de darla de baja");
        }
        pulseras.eliminar(p);
        registrar("Salida", "Pulsera", codigo, "Baja de pulsera del catálogo", p.getStockActual(), usuario);
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            repo.eliminarPulsera(c, codigo);
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
    }

    public synchronized void producir(String codigo, int cantidad, Usuario usuario) throws NegocioException {
        Pulsera p = buscarPulsera(codigo);
        if (p == null) {
            throw new NegocioException("La pulsera no existe");
        }
        if (cantidad <= 0) {
            throw new NegocioException("La cantidad a producir debe ser mayor a cero");
        }
        if (p.getReceta().estaVacia()) {
            throw new NegocioException("La pulsera " + p.getCodigo() + " no tiene receta: agrégala antes de producir para descontar su materia prima");
        }
        if (cantidad > MAX_PRODUCCION) {
            throw new NegocioException("No se pueden producir más de " + MAX_PRODUCCION + " piezas a la vez");
        }
        if (p.getStockActual() + cantidad > MAX_PIEZAS) {
            throw new NegocioException("El stock de una pulsera no puede pasar de " + MAX_PIEZAS + " piezas");
        }
        Nodo<Insumo> actual = p.getReceta().inicio;
        while (actual != null) {
            MateriaPrima m = buscarMaterial(actual.dato.getIdMaterial());
            if (m == null) {
                throw new NegocioException("El material " + actual.dato.getIdMaterial() + " de la receta ya no existe");
            }
            double requerido = actual.dato.getCantidadRequerida() * cantidad;
            if (m.getCantidadDisponible() < requerido) {
                throw new NegocioException("Materia prima insuficiente: " + m.getNombre() + " (requiere "
                        + numero(requerido) + " y hay " + numero(m.getCantidadDisponible()) + " " + m.getUnidadMedida() + ")");
            }
            actual = actual.siguiente;
        }
        actual = p.getReceta().inicio;
        while (actual != null) {
            MateriaPrima m = buscarMaterial(actual.dato.getIdMaterial());
            double requerido = actual.dato.getCantidadRequerida() * cantidad;
            m.setCantidadDisponible(redondear(m.getCantidadDisponible() - requerido));
            registrar("Salida", "Materia prima", m.getId(), "Consumo por producción de " + p.getNombre(), requerido, usuario);
            actual = actual.siguiente;
        }
        p.setStockActual(p.getStockActual() + cantidad);
        registrar("Entrada", "Pulsera", p.getCodigo(), "Producción de " + p.getNombre(), cantidad, usuario);
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            actual = p.getReceta().inicio;
            while (actual != null) {
                repo.actualizarMaterial(c, buscarMaterial(actual.dato.getIdMaterial()));
                actual = actual.siguiente;
            }
            repo.actualizarStockPulsera(c, p);
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
    }

    public Object[] filtrarMateriales(String texto, String categoria, String unidad) {
        String q = minusculas(texto);
        ListaSimple<MateriaPrima> resultado = new ListaSimple<>();
        Nodo<MateriaPrima> actual = materiales.inicio;
        while (actual != null) {
            MateriaPrima m = actual.dato;
            boolean coincideTexto = q.isEmpty()
                    || m.getId().toLowerCase().contains(q)
                    || m.getNombre().toLowerCase().contains(q);
            boolean coincideCategoria = vacio(categoria) || m.getCategoria().equals(categoria);
            boolean coincideUnidad = vacio(unidad) || m.getUnidadMedida().equals(unidad);
            if (coincideTexto && coincideCategoria && coincideUnidad) {
                resultado.insertarFinal(m);
            }
            actual = actual.siguiente;
        }
        return resultado.aArreglo();
    }

    public MateriaPrima buscarMaterial(String id) {
        Nodo<MateriaPrima> actual = materiales.inicio;
        while (actual != null) {
            if (actual.dato.getId().equals(id)) {
                return actual.dato;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    /**
     * Regresa el ID tal como está registrado aunque se escriba con otras mayúsculas
     * (mp-01 -> MP-01). Si no existe, regresa el texto sin cambios.
     */
    public String idMaterialRegistrado(String id) {
        Nodo<MateriaPrima> actual = materiales.inicio;
        while (actual != null) {
            if (actual.dato.getId().equalsIgnoreCase(id)) {
                return actual.dato.getId();
            }
            actual = actual.siguiente;
        }
        return id;
    }

    public synchronized void crearMaterial(MateriaPrima nuevo, Usuario usuario) throws NegocioException {
        validarMaterial(nuevo);
        validarNumero(nuevo.getCantidadDisponible(), MAX_CANTIDAD_MATERIAL, "La cantidad inicial");
        if (nuevo.getCantidadDisponible() < 0) {
            throw new NegocioException("La cantidad inicial no puede ser negativa");
        }
        validarPiezas(nuevo.getUnidadMedida(), nuevo.getCantidadDisponible(), "La cantidad inicial");
        validarClave(nuevo.getId(), "ID del material");
        validarNombreMaterialLibre(nuevo.getNombre(), "");
        if (nuevo.getId().isEmpty()) {
            nuevo.setId(siguienteIdMaterial());
        } else if (buscarMaterial(nuevo.getId()) != null) {
            throw new NegocioException("Ya existe un material con el ID " + nuevo.getId());
        }
        materiales.insertarFinal(nuevo);
        if (nuevo.getCantidadDisponible() > 0) {
            registrar("Entrada", "Materia prima", nuevo.getId(), "Alta con existencias iniciales", nuevo.getCantidadDisponible(), usuario);
        }
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            repo.insertarMaterial(c, nuevo);
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
    }

    public synchronized void actualizarMaterial(MateriaPrima datos, Usuario usuario) throws NegocioException {
        MateriaPrima m = buscarMaterial(datos.getId());
        if (m == null) {
            throw new NegocioException("El material no existe");
        }
        validarMaterial(datos);
        validarPiezas(datos.getUnidadMedida(), m.getCantidadDisponible(), "La existencia actual (" + numero(m.getCantidadDisponible()) + ")");
        validarNombreMaterialLibre(datos.getNombre(), m.getId());
        m.setNombre(datos.getNombre());
        m.setCategoria(datos.getCategoria());
        m.setUnidadMedida(datos.getUnidadMedida());
        m.setStockMinimo(datos.getStockMinimo());
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            repo.actualizarMaterial(c, m);
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
    }

    public synchronized void eliminarMaterial(String id, Usuario usuario) throws NegocioException {
        MateriaPrima m = buscarMaterial(id);
        if (m == null) {
            throw new NegocioException("El material no existe");
        }
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            Nodo<Insumo> insumo = actual.dato.getReceta().inicio;
            while (insumo != null) {
                if (insumo.dato.getIdMaterial().equals(id)) {
                    throw new NegocioException("No se puede eliminar: lo usa la receta de " + actual.dato.getNombre());
                }
                insumo = insumo.siguiente;
            }
            actual = actual.siguiente;
        }
        if (m.getCantidadDisponible() > 0) {
            throw new NegocioException("No se puede eliminar " + m.getNombre() + ": todavía hay "
                    + numero(m.getCantidadDisponible()) + " " + m.getUnidadMedida() + " en existencia");
        }
        materiales.eliminar(m);
        registrar("Salida", "Materia prima", id, "Baja de material", m.getCantidadDisponible(), usuario);
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            repo.eliminarMaterial(c, id);
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
    }

    public synchronized void reabastecer(String id, double cantidad, Usuario usuario) throws NegocioException {
        MateriaPrima m = buscarMaterial(id);
        if (m == null) {
            throw new NegocioException("El material no existe");
        }
        validarNumero(cantidad, MAX_CANTIDAD_MATERIAL, "La cantidad a reabastecer");
        if (cantidad <= 0) {
            throw new NegocioException("La cantidad debe ser mayor a cero");
        }
        validarPiezas(m.getUnidadMedida(), cantidad, "La cantidad a reabastecer");
        if (m.getCantidadDisponible() + cantidad > MAX_CANTIDAD_MATERIAL) {
            throw new NegocioException("La existencia de un material no puede pasar de " + numero(MAX_CANTIDAD_MATERIAL));
        }
        m.setCantidadDisponible(redondear(m.getCantidadDisponible() + cantidad));
        registrar("Entrada", "Materia prima", id, "Reabastecimiento / compra a proveedor", cantidad, usuario);
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            repo.actualizarMaterial(c, m);
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
    }

    public synchronized Venta registrarVenta(String[] codigos, int[] cantidades, String metodoPago, Usuario usuario) throws NegocioException {
        if (codigos.length == 0) {
            throw new NegocioException("Agrega al menos una pulsera a la venta");
        }
        if (codigos.length > MAX_RENGLONES_VENTA) {
            throw new NegocioException("Una venta admite máximo " + MAX_RENGLONES_VENTA + " renglones");
        }
        if (codigos.length != cantidades.length) {
            throw new NegocioException("Cada pulsera de la venta necesita su cantidad");
        }
        if (!contiene(metodosPago, metodoPago)) {
            throw new NegocioException("Selecciona un método de pago válido");
        }
        ListaSimple<DetalleVenta> detalles = new ListaSimple<>();
        int i = 0;
        while (i < codigos.length) {
            if (vacio(codigos[i])) {
                throw new NegocioException("Selecciona una pulsera en cada renglón de la venta");
            }
            Pulsera p = buscarPulsera(codigos[i].trim());
            if (p == null) {
                throw new NegocioException("La pulsera " + codigos[i] + " no existe");
            }
            if (cantidades[i] <= 0) {
                throw new NegocioException("La cantidad de " + p.getNombre() + " debe ser mayor a cero");
            }
            DetalleVenta detalle = buscarDetalle(detalles, p.getCodigo());
            int pedido = cantidades[i];
            if (detalle != null) {
                pedido = pedido + detalle.getCantidad();
            }
            if (p.getStockActual() < pedido) {
                throw new NegocioException("Stock insuficiente de " + p.getNombre() + ": disponible "
                        + p.getStockActual() + ", solicitado " + pedido);
            }
            if (detalle == null) {
                detalles.insertarFinal(new DetalleVenta(p.getCodigo(), p.getNombre(), p.getTipoPiedra(), cantidades[i], p.getPrecioVenta()));
            } else {
                detalle.sumarCantidad(cantidades[i]);
            }
            i++;
        }
        Venta venta = new Venta(siguienteIdVenta(), LocalDateTime.now(), detalles, metodoPago, usuario.getId());
        Nodo<DetalleVenta> actual = detalles.inicio;
        while (actual != null) {
            Pulsera p = buscarPulsera(actual.dato.getCodigoPulsera());
            p.setStockActual(p.getStockActual() - actual.dato.getCantidad());
            registrar("Salida", "Pulsera", p.getCodigo(), "Venta " + venta.getId(), actual.dato.getCantidad(), usuario);
            actual = actual.siguiente;
        }
        ventas.push(venta);
        actualizarAlertas();
        Connection c = abrirTransaccion();
        try {
            repo.insertarVenta(c, venta);
            actual = detalles.inicio;
            while (actual != null) {
                repo.actualizarStockPulsera(c, buscarPulsera(actual.dato.getCodigoPulsera()));
                actual = actual.siguiente;
            }
            confirmar(c);
        } catch (SQLException | RuntimeException e) {
            throw falloBaseDatos(c, e);
        }
        return venta;
    }

    public Object[] listarVentas() {
        return ventas.aArreglo();
    }

    public int totalPiezas() {
        int suma = 0;
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            suma = suma + actual.dato.getStockActual();
            actual = actual.siguiente;
        }
        return suma;
    }

    public double valorInventario() {
        double suma = 0;
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            suma = suma + actual.dato.getPrecioVenta() * actual.dato.getStockActual();
            actual = actual.siguiente;
        }
        return suma;
    }

    public double ventasDelDia() {
        LocalDate hoy = LocalDate.now();
        double suma = 0;
        Nodo<Venta> actual = ventas.cima;
        while (actual != null) {
            if (actual.dato.getFecha().toLocalDate().equals(hoy)) {
                suma = suma + actual.dato.getTotal();
            }
            actual = actual.siguiente;
        }
        return suma;
    }

    public double ingresosTotales() {
        double suma = 0;
        Nodo<Venta> actual = ventas.cima;
        while (actual != null) {
            suma = suma + actual.dato.getTotal();
            actual = actual.siguiente;
        }
        return suma;
    }

    public int numeroVentas() {
        return ventas.tamanio();
    }

    public double ticketPromedio() {
        if (ventas.estaVacia()) {
            return 0;
        }
        return ingresosTotales() / ventas.tamanio();
    }

    public int cantidadAlertas() {
        return alertas.tamanio();
    }

    public Object[] listarAlertas() {
        return alertas.listar();
    }

    public Alerta siguienteAlerta() {
        return alertas.verSiguiente();
    }

    public Object[] ultimosMovimientos(int limite) {
        return bitacora.aArreglo(limite);
    }

    public FilaReporte[] topPulseras(int dias, int limite) {
        ListaSimple<FilaReporte> filas = new ListaSimple<>();
        Nodo<Venta> venta = ventas.cima;
        while (venta != null) {
            if (dentroDelPeriodo(venta.dato, dias)) {
                Nodo<DetalleVenta> detalle = venta.dato.getDetalles().inicio;
                while (detalle != null) {
                    FilaReporte fila = buscarFila(filas, detalle.dato.getNombrePulsera(), detalle.dato.getCodigoPulsera());
                    if (fila == null) {
                        fila = new FilaReporte(detalle.dato.getNombrePulsera(), detalle.dato.getCodigoPulsera());
                        filas.insertarFinal(fila);
                    }
                    fila.acumular(detalle.dato.getCantidad(), detalle.dato.getSubtotal());
                    detalle = detalle.siguiente;
                }
            }
            venta = venta.siguiente;
        }
        FilaReporte[] arreglo = convertirFilas(filas);
        algoritmos.ordenarFilas(arreglo, "unidades");
        int tamanio = arreglo.length;
        if (limite < tamanio) {
            tamanio = limite;
        }
        FilaReporte[] top = new FilaReporte[tamanio];
        int i = 0;
        while (i < tamanio) {
            top[i] = arreglo[i];
            i++;
        }
        return top;
    }

    public FilaReporte[] ventasPorPiedra(int dias) {
        ListaSimple<FilaReporte> filas = new ListaSimple<>();
        double total = 0;
        Nodo<Venta> venta = ventas.cima;
        while (venta != null) {
            if (dentroDelPeriodo(venta.dato, dias)) {
                Nodo<DetalleVenta> detalle = venta.dato.getDetalles().inicio;
                while (detalle != null) {
                    FilaReporte fila = buscarFila(filas, detalle.dato.getTipoPiedra(), "");
                    if (fila == null) {
                        fila = new FilaReporte(detalle.dato.getTipoPiedra(), "");
                        filas.insertarFinal(fila);
                    }
                    fila.acumular(detalle.dato.getCantidad(), detalle.dato.getSubtotal());
                    total = total + detalle.dato.getSubtotal();
                    detalle = detalle.siguiente;
                }
            }
            venta = venta.siguiente;
        }
        FilaReporte[] arreglo = convertirFilas(filas);
        calcularPorcentajes(arreglo, total);
        algoritmos.ordenarFilas(arreglo, "monto");
        return arreglo;
    }

    public FilaReporte[] valuacionInventario() {
        ListaSimple<FilaReporte> filas = new ListaSimple<>();
        double total = 0;
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            Pulsera p = actual.dato;
            if (p.getStockActual() > 0) {
                FilaReporte fila = buscarFila(filas, p.getTipoPiedra(), p.getTalla());
                if (fila == null) {
                    fila = new FilaReporte(p.getTipoPiedra(), p.getTalla());
                    filas.insertarFinal(fila);
                }
                double valor = p.getPrecioVenta() * p.getStockActual();
                fila.acumular(p.getStockActual(), valor);
                total = total + valor;
            }
            actual = actual.siguiente;
        }
        FilaReporte[] arreglo = convertirFilas(filas);
        calcularPorcentajes(arreglo, total);
        algoritmos.ordenarFilas(arreglo, "monto");
        return arreglo;
    }

    private void calcularPorcentajes(FilaReporte[] filas, double total) {
        int i = 0;
        while (i < filas.length) {
            if (total == 0) {
                filas[i].setPorcentaje(0);
            } else {
                filas[i].setPorcentaje(filas[i].getMonto() * 100 / total);
            }
            i++;
        }
    }

    private FilaReporte buscarFila(ListaSimple<FilaReporte> filas, String etiqueta, String extra) {
        Nodo<FilaReporte> actual = filas.inicio;
        while (actual != null) {
            if (actual.dato.getEtiqueta().equals(etiqueta) && actual.dato.getExtra().equals(extra)) {
                return actual.dato;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    private DetalleVenta buscarDetalle(ListaSimple<DetalleVenta> detalles, String codigo) {
        Nodo<DetalleVenta> actual = detalles.inicio;
        while (actual != null) {
            if (actual.dato.getCodigoPulsera().equals(codigo)) {
                return actual.dato;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    private boolean dentroDelPeriodo(Venta venta, int dias) {
        if (dias <= 0) {
            return true;
        }
        return venta.getFecha().isAfter(LocalDateTime.now().minusDays(dias));
    }

    private Pulsera[] convertirPulseras(ListaSimple<Pulsera> lista) {
        Pulsera[] arreglo = new Pulsera[lista.tamanio()];
        Nodo<Pulsera> actual = lista.inicio;
        int i = 0;
        while (actual != null) {
            arreglo[i] = actual.dato;
            actual = actual.siguiente;
            i++;
        }
        return arreglo;
    }

    private FilaReporte[] convertirFilas(ListaSimple<FilaReporte> lista) {
        FilaReporte[] arreglo = new FilaReporte[lista.tamanio()];
        Nodo<FilaReporte> actual = lista.inicio;
        int i = 0;
        while (actual != null) {
            arreglo[i] = actual.dato;
            actual = actual.siguiente;
            i++;
        }
        return arreglo;
    }

    private void validarPulsera(Pulsera p) throws NegocioException {
        if (vacio(p.getNombre())) {
            throw new NegocioException("El nombre de la pulsera es obligatorio");
        }
        validarLargo(p.getNombre(), 100, "nombre");
        validarNombre(p.getNombre(), "nombre de la pulsera");
        if (vacio(p.getTipoPiedra())) {
            throw new NegocioException("El tipo de piedra es obligatorio");
        }
        validarLargo(p.getTipoPiedra(), 50, "tipo de piedra");
        if (!p.getTipoPiedra().matches("[\\p{L} ]+")) {
            throw new NegocioException("El tipo de piedra solo admite letras y espacios (ejemplo: Cuarzo rosa)");
        }
        validarLargo(p.getDiseno(), 30, "diseño");
        if (!vacio(p.getDiseno()) && !p.getDiseno().matches("[\\p{L}\\p{N} ]+")) {
            throw new NegocioException("El diseño solo admite letras, números y espacios");
        }
        validarLargo(p.getDescripcion(), 400, "descripción");
        if (!contiene(tallas, p.getTalla())) {
            throw new NegocioException("Selecciona una talla válida");
        }
        validarNumero(p.getPrecioVenta(), MAX_PRECIO, "El precio");
        if (p.getPrecioVenta() <= 0) {
            throw new NegocioException("El precio de venta debe ser mayor a cero");
        }
        if (p.getStockMinimo() < 0) {
            throw new NegocioException("El stock mínimo no puede ser negativo");
        }
        if (p.getStockMinimo() > MAX_PIEZAS) {
            throw new NegocioException("El stock mínimo no puede pasar de " + MAX_PIEZAS + " piezas");
        }
        ListaSimple<String> usados = new ListaSimple<>();
        Nodo<Insumo> actual = p.getReceta().inicio;
        while (actual != null) {
            String id = actual.dato.getIdMaterial();
            MateriaPrima material = buscarMaterial(id);
            if (material == null) {
                throw new NegocioException("La receta usa un material que no existe: " + id);
            }
            validarPiezas(material.getUnidadMedida(), actual.dato.getCantidadRequerida(),
                    "La cantidad de " + id + " (" + material.getNombre() + ") en la receta");
            if (usados.buscar(id)) {
                throw new NegocioException("La receta tiene el material " + id + " repetido; súmalo en un solo renglón");
            }
            usados.insertarFinal(id);
            validarNumero(actual.dato.getCantidadRequerida(), MAX_CANTIDAD_RECETA, "La cantidad de " + id + " en la receta");
            if (actual.dato.getCantidadRequerida() <= 0) {
                throw new NegocioException("Las cantidades de la receta deben ser mayores a cero");
            }
            actual = actual.siguiente;
        }
    }

    private void validarMaterial(MateriaPrima m) throws NegocioException {
        if (vacio(m.getNombre())) {
            throw new NegocioException("El nombre del insumo es obligatorio");
        }
        validarLargo(m.getNombre(), 100, "nombre");
        validarNombre(m.getNombre(), "nombre del material");
        if (!contiene(categorias, m.getCategoria())) {
            throw new NegocioException("Selecciona una categoría válida");
        }
        if (!contiene(unidades, m.getUnidadMedida())) {
            throw new NegocioException("Selecciona una unidad de medida válida");
        }
        validarNumero(m.getStockMinimo(), MAX_CANTIDAD_MATERIAL, "El stock mínimo");
        if (m.getStockMinimo() < 0) {
            throw new NegocioException("El stock mínimo no puede ser negativo");
        }
        validarPiezas(m.getUnidadMedida(), m.getStockMinimo(), "El stock mínimo");
    }

    /** Dos pulseras no pueden llamarse igual (sin importar mayúsculas); excepto la que se está editando. */
    private void validarNombrePulseraLibre(String nombre, String codigoPropio) throws NegocioException {
        Nodo<Pulsera> actual = pulseras.inicio;
        while (actual != null) {
            if (actual.dato.getNombre().equalsIgnoreCase(nombre) && !actual.dato.getCodigo().equals(codigoPropio)) {
                throw new NegocioException("Ya existe una pulsera llamada " + actual.dato.getNombre() + " (" + actual.dato.getCodigo() + ")");
            }
            actual = actual.siguiente;
        }
    }

    private void validarNombreMaterialLibre(String nombre, String idPropio) throws NegocioException {
        Nodo<MateriaPrima> actual = materiales.inicio;
        while (actual != null) {
            if (actual.dato.getNombre().equalsIgnoreCase(nombre) && !actual.dato.getId().equals(idPropio)) {
                throw new NegocioException("Ya existe un material llamado " + actual.dato.getNombre() + " (" + actual.dato.getId() + ")");
            }
            actual = actual.siguiente;
        }
    }

    /** Rechaza NaN, infinito, números demasiado grandes y más de 2 decimales. */
    private void validarNumero(double valor, double maximo, String campo) throws NegocioException {
        if (Double.isNaN(valor) || Double.isInfinite(valor)) {
            throw new NegocioException(campo + " debe ser un número válido");
        }
        if (valor > maximo) {
            throw new NegocioException(campo + " no puede ser mayor a " + numero(maximo));
        }
        if (Math.abs(valor * 100 - Math.round(valor * 100)) > 0.000001) {
            throw new NegocioException(campo + " admite máximo 2 decimales");
        }
    }

    /** Lo que se mide en piezas no puede llevar decimales. */
    private void validarPiezas(String unidad, double valor, String campo) throws NegocioException {
        if (unidad.equals("piezas") && valor != Math.rint(valor)) {
            throw new NegocioException(campo + " debe ser un número entero porque el material se mide en piezas");
        }
    }

    /** Un nombre debe tener al menos una letra y solo letras, números, espacios y . , - ' ( ) / # & */
    private void validarNombre(String nombre, String campo) throws NegocioException {
        if (!nombre.matches(".*\\p{L}.*")) {
            throw new NegocioException("El " + campo + " debe contener letras, no solo números o símbolos");
        }
        if (!nombre.matches("[\\p{L}\\p{N} .,'()/#&-]+")) {
            throw new NegocioException("El " + campo + " tiene caracteres no permitidos; usa letras, números, espacios y . , - ' ( ) / # &");
        }
    }

    private void validarLargo(String texto, int maximo, String campo) throws NegocioException {
        if (texto != null && texto.length() > maximo) {
            throw new NegocioException("El campo " + campo + " admite máximo " + maximo + " caracteres");
        }
    }

    /** Códigos escritos a mano: hasta 10 letras, números o guiones (vacío = se asigna automático). */
    private void validarClave(String clave, String campo) throws NegocioException {
        if (clave.isEmpty()) {
            return;
        }
        if (clave.length() > 10 || !clave.matches("[A-Za-z0-9-]+")) {
            throw new NegocioException("El " + campo + " solo admite letras, números y guiones (máximo 10)");
        }
    }

    private void actualizarAlertas() {
        Object[] pendientes = alertas.listar();
        int i = 0;
        while (i < pendientes.length) {
            Alerta a = (Alerta) pendientes[i];
            boolean existe;
            if (a.getTipo().equals("Pulsera")) {
                existe = buscarPulsera(a.getId()) != null;
            } else {
                existe = buscarMaterial(a.getId()) != null;
            }
            if (!existe) {
                alertas.retirar(a.getTipo(), a.getId());
            }
            i++;
        }

        Nodo<Pulsera> pulsera = pulseras.inicio;
        while (pulsera != null) {
            Pulsera p = pulsera.dato;
            if (p.isBajo()) {
                alertas.encolar(new Alerta("Pulsera", p.getCodigo(), p.getNombre(), p.getStockActual(), p.getStockMinimo()));
            } else {
                alertas.retirar("Pulsera", p.getCodigo());
            }
            pulsera = pulsera.siguiente;
        }
        Nodo<MateriaPrima> material = materiales.inicio;
        while (material != null) {
            MateriaPrima m = material.dato;
            if (m.isBajo()) {
                alertas.encolar(new Alerta("Materia prima", m.getId(), m.getNombre(), m.getCantidadDisponible(), m.getStockMinimo()));
            } else {
                alertas.retirar("Materia prima", m.getId());
            }
            material = material.siguiente;
        }
    }

    private void registrar(String tipo, String categoria, String referencia, String detalle, double cantidad, Usuario usuario) {
        registrar(LocalDateTime.now(), tipo, categoria, referencia, detalle, cantidad, usuario.getNombre());
    }

    private void registrar(LocalDateTime fecha, String tipo, String categoria, String referencia,
                           String detalle, double cantidad, String usuario) {
        Movimiento m = new Movimiento(fecha, tipo, categoria, referencia, detalle, cantidad, usuario);
        bitacora.push(m);
        movimientosPendientes.insertarFinal(m);
    }

    private String siguienteCodigoPulsera() {
        int n = pulseras.tamanio() + 1;
        while (buscarPulsera(String.format("%03d", n)) != null) {
            n++;
        }
        return String.format("%03d", n);
    }

    private String siguienteIdMaterial() {
        int n = materiales.tamanio() + 1;
        while (buscarMaterial(String.format("MP-%02d", n)) != null) {
            n++;
        }
        return String.format("MP-%02d", n);
    }

    private String siguienteIdVenta() {
        contadorVentas++;
        return String.format("V-%03d", contadorVentas);
    }

    private boolean contiene(String[] opciones, String valor) {
        int i = 0;
        while (i < opciones.length) {
            if (opciones[i].equals(valor)) {
                return true;
            }
            i++;
        }
        return false;
    }

    private boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private String minusculas(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.trim().toLowerCase();
    }

    private double redondear(double valor) {
        return Math.round(valor * 100) / 100.0;
    }

    private String numero(double valor) {
        if (valor == (int) valor) {
            return String.valueOf((int) valor);
        }
        return String.valueOf(redondear(valor));
    }
}
