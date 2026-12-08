package com.proyecto.servicio;

import com.proyecto.estructuras.Cola;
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
    private Cola<Alerta> alertas = new Cola<>();
    private Algoritmos algoritmos = new Algoritmos();
    private int contadorVentas = 0;

    public Almacen() {
        cargarDatosIniciales();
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
            if (u.getCorreo().equalsIgnoreCase(correo) && u.getPassword().equals(password)) {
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

    public void crearPulsera(Pulsera nueva, Usuario usuario) throws NegocioException {
        validarPulsera(nueva);
        if (nueva.getStockActual() < 0) {
            throw new NegocioException("Las existencias iniciales no pueden ser negativas");
        }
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
    }

    public void actualizarPulsera(Pulsera datos, Usuario usuario) throws NegocioException {
        Pulsera p = buscarPulsera(datos.getCodigo());
        if (p == null) {
            throw new NegocioException("La pulsera no existe");
        }
        validarPulsera(datos);
        p.setNombre(datos.getNombre());
        p.setTipoPiedra(datos.getTipoPiedra());
        p.setDiseno(datos.getDiseno());
        p.setTalla(datos.getTalla());
        p.setDescripcion(datos.getDescripcion());
        p.setPrecioVenta(datos.getPrecioVenta());
        p.setStockMinimo(datos.getStockMinimo());
        p.setReceta(datos.getReceta());
        actualizarAlertas();
    }

    public void eliminarPulsera(String codigo, Usuario usuario) throws NegocioException {
        Pulsera p = buscarPulsera(codigo);
        if (p == null) {
            throw new NegocioException("La pulsera no existe");
        }
        pulseras.eliminar(p);
        registrar("Salida", "Pulsera", codigo, "Baja de pulsera del catálogo", p.getStockActual(), usuario);
        actualizarAlertas();
    }

    public void producir(String codigo, int cantidad, Usuario usuario) throws NegocioException {
        Pulsera p = buscarPulsera(codigo);
        if (p == null) {
            throw new NegocioException("La pulsera no existe");
        }
        if (cantidad <= 0) {
            throw new NegocioException("La cantidad a producir debe ser mayor a cero");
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

    public void crearMaterial(MateriaPrima nuevo, Usuario usuario) throws NegocioException {
        validarMaterial(nuevo);
        if (nuevo.getCantidadDisponible() < 0) {
            throw new NegocioException("La cantidad inicial no puede ser negativa");
        }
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
    }

    public void actualizarMaterial(MateriaPrima datos, Usuario usuario) throws NegocioException {
        MateriaPrima m = buscarMaterial(datos.getId());
        if (m == null) {
            throw new NegocioException("El material no existe");
        }
        validarMaterial(datos);
        m.setNombre(datos.getNombre());
        m.setCategoria(datos.getCategoria());
        m.setUnidadMedida(datos.getUnidadMedida());
        m.setStockMinimo(datos.getStockMinimo());
        actualizarAlertas();
    }

    public void eliminarMaterial(String id, Usuario usuario) throws NegocioException {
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
        materiales.eliminar(m);
        registrar("Salida", "Materia prima", id, "Baja de material", m.getCantidadDisponible(), usuario);
        actualizarAlertas();
    }

    public void reabastecer(String id, double cantidad, Usuario usuario) throws NegocioException {
        MateriaPrima m = buscarMaterial(id);
        if (m == null) {
            throw new NegocioException("El material no existe");
        }
        if (cantidad <= 0) {
            throw new NegocioException("La cantidad debe ser mayor a cero");
        }
        m.setCantidadDisponible(redondear(m.getCantidadDisponible() + cantidad));
        registrar("Entrada", "Materia prima", id, "Reabastecimiento / compra a proveedor", cantidad, usuario);
        actualizarAlertas();
    }

    public Venta registrarVenta(String[] codigos, int[] cantidades, String metodoPago, Usuario usuario) throws NegocioException {
        if (codigos.length == 0) {
            throw new NegocioException("Agrega al menos una pulsera a la venta");
        }
        if (!contiene(metodosPago, metodoPago)) {
            throw new NegocioException("Selecciona un método de pago válido");
        }
        ListaSimple<DetalleVenta> detalles = new ListaSimple<>();
        int i = 0;
        while (i < codigos.length) {
            Pulsera p = buscarPulsera(codigos[i]);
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
        return alertas.aArreglo();
    }

    public Alerta siguienteAlerta() {
        if (alertas.estaVacia()) {
            return null;
        }
        return alertas.peek();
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
        if (vacio(p.getTipoPiedra())) {
            throw new NegocioException("El tipo de piedra es obligatorio");
        }
        if (!contiene(tallas, p.getTalla())) {
            throw new NegocioException("Selecciona una talla válida");
        }
        if (p.getPrecioVenta() < 0 || p.getStockMinimo() < 0) {
            throw new NegocioException("El precio y el stock mínimo no pueden ser negativos");
        }
        Nodo<Insumo> actual = p.getReceta().inicio;
        while (actual != null) {
            if (buscarMaterial(actual.dato.getIdMaterial()) == null) {
                throw new NegocioException("La receta usa un material que no existe: " + actual.dato.getIdMaterial());
            }
            actual = actual.siguiente;
        }
    }

    private void validarMaterial(MateriaPrima m) throws NegocioException {
        if (vacio(m.getNombre())) {
            throw new NegocioException("El nombre del insumo es obligatorio");
        }
        if (!contiene(categorias, m.getCategoria())) {
            throw new NegocioException("Selecciona una categoría válida");
        }
        if (!contiene(unidades, m.getUnidadMedida())) {
            throw new NegocioException("Selecciona una unidad de medida válida");
        }
        if (m.getStockMinimo() < 0) {
            throw new NegocioException("El stock mínimo no puede ser negativo");
        }
    }

    /*
     * Mantiene la cola de alertas en orden de llegada (FIFO):
     * 1) Desencola cada alerta existente; si el elemento sigue con stock bajo vuelve a
     *    encolarse (con sus cantidades actualizadas) conservando su lugar; si ya se repuso
     *    o fue eliminado, sale de la cola.
     * 2) Los elementos que acaban de quedar con stock bajo se encolan al final.
     * Así la alerta más antigua siempre queda al frente.
     */
    private void actualizarAlertas() {
        Cola<Alerta> vigentes = new Cola<>();
        while (!alertas.estaVacia()) {
            Alerta anterior = alertas.desencolar();
            Alerta actualizada = alertaVigente(anterior.getTipo(), anterior.getId());
            if (actualizada != null) {
                vigentes.encolar(actualizada);
            }
        }

        Nodo<Pulsera> pulsera = pulseras.inicio;
        while (pulsera != null) {
            Pulsera p = pulsera.dato;
            if (p.isBajo() && !enCola(vigentes, "Pulsera", p.getCodigo())) {
                vigentes.encolar(new Alerta("Pulsera", p.getCodigo(), p.getNombre(), p.getStockActual(), p.getStockMinimo()));
            }
            pulsera = pulsera.siguiente;
        }
        Nodo<MateriaPrima> material = materiales.inicio;
        while (material != null) {
            MateriaPrima m = material.dato;
            if (m.isBajo() && !enCola(vigentes, "Materia prima", m.getId())) {
                vigentes.encolar(new Alerta("Materia prima", m.getId(), m.getNombre(), m.getCantidadDisponible(), m.getStockMinimo()));
            }
            material = material.siguiente;
        }
        alertas = vigentes;
    }

    private Alerta alertaVigente(String tipo, String id) {
        if (tipo.equals("Pulsera")) {
            Pulsera p = buscarPulsera(id);
            if (p != null && p.isBajo()) {
                return new Alerta("Pulsera", p.getCodigo(), p.getNombre(), p.getStockActual(), p.getStockMinimo());
            }
            return null;
        }
        MateriaPrima m = buscarMaterial(id);
        if (m != null && m.isBajo()) {
            return new Alerta("Materia prima", m.getId(), m.getNombre(), m.getCantidadDisponible(), m.getStockMinimo());
        }
        return null;
    }

    private boolean enCola(Cola<Alerta> cola, String tipo, String id) {
        Nodo<Alerta> actual = cola.frente;
        while (actual != null) {
            if (actual.dato.getTipo().equals(tipo) && actual.dato.getId().equals(id)) {
                return true;
            }
            actual = actual.siguiente;
        }
        return false;
    }

    private void registrar(String tipo, String categoria, String referencia, String detalle, double cantidad, Usuario usuario) {
        registrar(LocalDateTime.now(), tipo, categoria, referencia, detalle, cantidad, usuario.getNombre());
    }

    private void registrar(LocalDateTime fecha, String tipo, String categoria, String referencia,
                           String detalle, double cantidad, String usuario) {
        bitacora.push(new Movimiento(fecha, tipo, categoria, referencia, detalle, cantidad, usuario));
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

    private void cargarDatosIniciales() {
        Usuario admin = new Usuario("U-01", "Administrador", "admin@stockstone.com", "admin123", "Administrador");
        Usuario vendedor = new Usuario("U-02", "Vendedor", "vendedor@stockstone.com", "vendedor123", "Vendedor");
        usuarios.insertarFinal(admin);
        usuarios.insertarFinal(vendedor);

        materiales.insertarFinal(material("MP-01", "Cuenta Ónix Mate 8mm", "Piedra/Cuenta", 500, "piezas", 100));
        materiales.insertarFinal(material("MP-02", "Cuenta Obsidiana 8mm", "Piedra/Cuenta", 400, "piezas", 100));
        materiales.insertarFinal(material("MP-03", "Cuenta Cuarzo Rosa 8mm", "Piedra/Cuenta", 90, "piezas", 100));
        materiales.insertarFinal(material("MP-04", "Cuenta Amatista 8mm", "Piedra/Cuenta", 300, "piezas", 100));
        materiales.insertarFinal(material("MP-05", "Cuenta Ágata 8mm", "Piedra/Cuenta", 250, "piezas", 80));
        materiales.insertarFinal(material("MP-06", "Hilo elástico 0.8mm", "Hilo/Elástico", 60, "metros", 15));
        materiales.insertarFinal(material("MP-07", "Dije plata", "Dije/Herraje", 18, "piezas", 10));
        materiales.insertarFinal(material("MP-08", "Bolsa de empaque", "Empaque", 40, "piezas", 20));

        Pulsera p1 = pulsera("001", "Pulsera Energía Oscura", "Ónix mate", "Clásico", "M",
                "Ónix mate de 8mm con elástico reforzado", 350, 12, 5);
        p1.agregarInsumo("MP-01", 21);
        p1.agregarInsumo("MP-06", 0.5);
        pulseras.insertarInicio(p1);

        Pulsera p2 = pulsera("002", "Pulsera Noche Profunda", "Obsidiana", "Trenzado", "L",
                "Obsidiana con acabado trenzado", 420, 8, 4);
        p2.agregarInsumo("MP-02", 23);
        p2.agregarInsumo("MP-06", 0.5);
        pulseras.insertarInicio(p2);

        Pulsera p3 = pulsera("003", "Pulsera Amor Suave", "Cuarzo rosa", "Clásico", "S",
                "Cuarzo rosa para uso diario", 380, 3, 5);
        p3.agregarInsumo("MP-03", 19);
        p3.agregarInsumo("MP-06", 0.5);
        pulseras.insertarInicio(p3);

        Pulsera p4 = pulsera("004", "Pulsera Calma Violeta", "Amatista", "Con dije", "M",
                "Amatista con dije de plata", 450, 10, 4);
        p4.agregarInsumo("MP-04", 21);
        p4.agregarInsumo("MP-07", 1);
        p4.agregarInsumo("MP-06", 0.5);
        pulseras.insertarInicio(p4);

        Pulsera p5 = pulsera("005", "Pulsera Tierra Viva", "Ágata", "Clásico", "L",
                "Ágata natural en tonos tierra", 390, 15, 5);
        p5.agregarInsumo("MP-05", 23);
        p5.agregarInsumo("MP-06", 0.5);
        pulseras.insertarInicio(p5);

        Pulsera p6 = pulsera("006", "Pulsera Sombra Mate", "Ónix mate", "Con dije", "L",
                "Ónix mate con dije de plata", 410, 0, 3);
        p6.agregarInsumo("MP-01", 23);
        p6.agregarInsumo("MP-07", 1);
        p6.agregarInsumo("MP-06", 0.5);
        pulseras.insertarInicio(p6);

        Pulsera p7 = pulsera("007", "Pulsera Aurora", "Cuarzo rosa", "Ajustable", "Ajustable",
                "Cuarzo rosa con cierre ajustable", 360, 9, 4);
        p7.agregarInsumo("MP-03", 20);
        p7.agregarInsumo("MP-06", 0.5);
        pulseras.insertarInicio(p7);

        Pulsera p8 = pulsera("008", "Pulsera Eclipse", "Obsidiana", "Trenzado", "M",
                "Obsidiana trenzada talla mediana", 400, 7, 4);
        p8.agregarInsumo("MP-02", 21);
        p8.agregarInsumo("MP-06", 0.5);
        pulseras.insertarInicio(p8);

        LocalDateTime ahora = LocalDateTime.now();
        semillaVenta(ahora.minusDays(25).withHour(11).withMinute(20), "Efectivo", vendedor,
                new String[]{"001", "003"}, new int[]{2, 1});
        semillaVenta(ahora.minusDays(18).withHour(16).withMinute(5), "Tarjeta", admin,
                new String[]{"004", "005"}, new int[]{1, 2});
        semillaVenta(ahora.minusDays(12).withHour(12).withMinute(40), "Transferencia", vendedor,
                new String[]{"002", "007"}, new int[]{1, 2});
        semillaVenta(ahora.minusDays(9).withHour(10).withMinute(15), "Efectivo", vendedor,
                new String[]{"001"}, new int[]{3});
        semillaVenta(ahora.minusDays(6).withHour(17).withMinute(30), "Tarjeta", admin,
                new String[]{"005", "008", "006"}, new int[]{1, 1, 2});
        semillaVenta(ahora.minusDays(4).withHour(13).withMinute(10), "Efectivo", vendedor,
                new String[]{"003", "007"}, new int[]{2, 1});
        semillaVenta(ahora.minusDays(2).withHour(15).withMinute(45), "Efectivo", vendedor,
                new String[]{"001", "004"}, new int[]{2, 2});
        semillaVenta(ahora.minusDays(1).withHour(11).withMinute(0), "Tarjeta", admin,
                new String[]{"002", "008"}, new int[]{2, 1});
        semillaVenta(ahora.minusMinutes(40), "Efectivo", vendedor,
                new String[]{"001", "005"}, new int[]{1, 1});
        semillaVenta(ahora.minusMinutes(10), "Tarjeta", admin,
                new String[]{"004", "007"}, new int[]{1, 1});

        actualizarAlertas();
    }

    private MateriaPrima material(String id, String nombre, String categoria, double cantidad, String unidad, double minimo) {
        MateriaPrima m = new MateriaPrima();
        m.setId(id);
        m.setNombre(nombre);
        m.setCategoria(categoria);
        m.setCantidadDisponible(cantidad);
        m.setUnidadMedida(unidad);
        m.setStockMinimo(minimo);
        return m;
    }

    private Pulsera pulsera(String codigo, String nombre, String piedra, String diseno, String talla,
                            String descripcion, double precio, int stock, int minimo) {
        Pulsera p = new Pulsera();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setTipoPiedra(piedra);
        p.setDiseno(diseno);
        p.setTalla(talla);
        p.setDescripcion(descripcion);
        p.setPrecioVenta(precio);
        p.setStockActual(stock);
        p.setStockMinimo(minimo);
        return p;
    }

    private void semillaVenta(LocalDateTime fecha, String metodo, Usuario vendedor, String[] codigos, int[] cantidades) {
        ListaSimple<DetalleVenta> detalles = new ListaSimple<>();
        int i = 0;
        while (i < codigos.length) {
            Pulsera p = buscarPulsera(codigos[i]);
            detalles.insertarFinal(new DetalleVenta(p.getCodigo(), p.getNombre(), p.getTipoPiedra(), cantidades[i], p.getPrecioVenta()));
            i++;
        }
        Venta venta = new Venta(siguienteIdVenta(), fecha, detalles, metodo, vendedor.getId());
        ventas.push(venta);
        Nodo<DetalleVenta> actual = detalles.inicio;
        while (actual != null) {
            registrar(fecha, "Salida", "Pulsera", actual.dato.getCodigoPulsera(), "Venta " + venta.getId(), actual.dato.getCantidad(), vendedor.getNombre());
            actual = actual.siguiente;
        }
    }
}
