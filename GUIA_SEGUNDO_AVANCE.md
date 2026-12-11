# Guía del segundo avance - Stock Stone

Esta guía trae el contenido para el **documento** y el guion para el **video** que piden las reglas del segundo avance.

---

# PARTE A. DOCUMENTO

## 1. Portada

Sistema de Control de Inventario para Pulseras Artesanales (Stock Stone)
Materia: Estructura de datos | Maestra: Nelida Baron Perez | Grado: 4° Grupo: E

Equipo:
- Ramirez Pineda Lian Joel
- Linares Noriega David
- Rodriguez Sandoval Leonardo
- Flores Avilez Angel Rafael

(Copiados del primer avance. Verifiquen la escritura de cada nombre antes de entregar: según las reglas, un nombre mal escrito o ausente no recibe calificación.)

## 2. Nombre del proyecto y descripción breve

**Stock Stone** es una aplicación web (Servlets y JSP en Java, con base de datos Oracle) para un negocio de joyería artesanal de pulseras de piedras naturales. Permite:

- Registrar y consultar pulseras terminadas y la materia prima (cuentas, elástico, dijes, empaque).
- Registrar ventas, que descuentan automáticamente el inventario y se guardan en un historial.
- Registrar producción de pulseras, que descuenta la materia prima según una receta.
- Avisar cuando una pulsera o un insumo llega a su stock mínimo.
- Mostrar reportes: más vendidas, ventas por piedra, valuación del inventario y lista de reabastecimiento.

Hay dos roles: Administrador (acceso total) y Vendedor (consulta pulseras y registra ventas).

## 3. Selección y justificación de las estructuras de datos

Las tres estructuras están **implementadas por el equipo** en el paquete `com.proyecto.estructuras` con nodos enlazados (`Nodo<T>`: un dato y una referencia al siguiente). No se usan las colecciones de Java (`ArrayList`, `LinkedList`, `Queue`).

| Estructura | Qué almacena | Funcionalidades donde se usa | Por qué es adecuada |
|---|---|---|---|
| **Lista enlazada simple (`ListaSimple<T>`)** | Pulseras, materias primas, usuarios y la receta de cada pulsera | Inventario de pulseras, materia prima, búsqueda y filtros, login, producción | Los catálogos se recorren completos para listar y filtrar; insertar y eliminar no obliga a desplazar elementos como en un arreglo |
| **Pila (`Pila<T>`)** | Ventas realizadas y movimientos de inventario (bitácora) | Historial de ventas, bitácora de movimientos, panel de notificaciones, reportes por periodo | LIFO: cada venta o movimiento nuevo es el más reciente y queda en la cima (`push` en O(1)); al recorrerla desde la cima el historial sale del más nuevo al más antiguo |
| **Cola (`Cola<T>`)**, usada por el TAD `ColaAlertas` | Alertas de stock bajo (pulseras e insumos) | Contador de "Stock bajo" del Dashboard, campana, lista crítica de reabastecimiento | FIFO: las alertas se atienden en el orden en que se generaron; la más antigua está al frente. Salen de la cola cuando el producto se repone |

## 4. Tipo Abstracto de Dato (TAD)

### TAD: `ColaAlertas` (`com.proyecto.estructuras.ColaAlertas`)

- **Datos:** cola FIFO de objetos `Alerta` (tipo, id, nombre, existencia actual, mínimo), sin alertas repetidas para el mismo elemento.
- **Representación interna (oculta):** una `Cola<Alerta>` propia, privada. Quien usa el TAD (`Almacen`) solo conoce las operaciones de abajo y nunca toca los nodos. Internamente, el TAD solo usa las operaciones de la cola (`encolar`, `desencolar`, `peek`): para buscar o actualizar una alerta "rota" la cola completa una vez, de modo que el orden se conserva.
- **Operaciones:**

| Operación | Descripción |
|---|---|
| `encolar(Alerta a)` | Si el elemento no tiene alerta, la agrega al final; si ya la tiene, solo actualiza sus cantidades (conserva su lugar) |
| `verSiguiente() : Alerta` | Devuelve la alerta del frente sin quitarla; `null` si no hay |
| `atender() : Alerta` | Quita y devuelve la alerta del frente; `null` si no hay |
| `retirar(tipo, id)` | Quita la alerta de un elemento ya repuesto o eliminado |
| `contiene(tipo, id) : boolean` | `true` si el elemento tiene una alerta pendiente |
| `listar() : Alerta[]` | Copia de las alertas en orden de llegada |
| `tamanio() : int` | Cantidad de alertas pendientes |
| `estaVacia() : boolean` | `true` si no hay alertas |

- **Comportamiento esperado:** la primera alerta generada es la primera en la lista. Cada vez que cambia una existencia, el sistema revisa: si `stock <= stockMinimo` se encola; si no, se retira. Si un elemento se elimina del catálogo, su alerta también se retira.

## 4.1 Algoritmos

| Algoritmo | Dónde | Para qué |
|---|---|---|
| **Ordenamiento burbuja** | `Algoritmos.ordenarPulseras` y `Algoritmos.ordenarFilas` | Ordenar el inventario por código, nombre, precio o stock, y ordenar los reportes por unidades o monto |
| **Búsqueda binaria** | `Algoritmos.busquedaBinaria`, llamada desde `Almacen.buscarPulseraBinaria` | Buscar una pulsera por código en la pantalla de Inventario: primero se ordena el arreglo por código y luego se parte a la mitad en cada paso |

## 5. Funcionalidades en pseudocódigo

### Funcionalidad 1: Registrar venta (ListaSimple + Pila + TAD ColaAlertas)

```
FUNCION registrarVenta(items, metodoPago, usuario)
    SI items esta vacio ENTONCES ERROR "Agrega al menos una pulsera"
    detalles <- lista vacia

    PARA CADA (codigo, cantidad) EN items HACER
        pulsera <- buscarPulsera(codigo)              // recorre la ListaSimple de pulseras
        SI pulsera = nulo ENTONCES ERROR "La pulsera no existe"
        SI pulsera.stockActual < cantidad ENTONCES
            ERROR "Stock insuficiente: disponible X, solicitado Y"
        FIN SI
        detalles.agregar(DetalleVenta(pulsera, cantidad, pulsera.precioVenta))
    FIN PARA

    venta <- nueva Venta(nuevoId, fechaActual, detalles, metodoPago, usuario)

    PARA CADA d EN detalles HACER
        pulsera.stockActual <- pulsera.stockActual - d.cantidad
        bitacora.push(Movimiento("Salida", pulsera, d.cantidad))      // Pila: queda en la cima
    FIN PARA

    historialVentas.push(venta)                                       // Pila: la más reciente arriba
    actualizarAlertas()                                               // TAD ColaAlertas
    RETORNAR venta
FIN FUNCION
```

### Funcionalidad 2: Registrar producción y alertas de stock bajo (ListaSimple + Pila + TAD ColaAlertas)

```
FUNCION producir(codigo, cantidad, usuario)
    pulsera <- buscarPulsera(codigo)
    SI pulsera = nulo O cantidad <= 0 ENTONCES ERROR

    PARA CADA insumo EN pulsera.receta HACER                 // primero solo verifica
        material <- buscarMaterial(insumo.idMaterial)        // recorre la ListaSimple de materiales
        SI material.cantidadDisponible < insumo.cantidad * cantidad ENTONCES
            ERROR "Materia prima insuficiente"
        FIN SI
    FIN PARA

    PARA CADA insumo EN pulsera.receta HACER                 // despues descuenta
        material.cantidadDisponible <- material.cantidadDisponible - insumo.cantidad * cantidad
        bitacora.push(Movimiento("Salida", material, ...))
    FIN PARA

    pulsera.stockActual <- pulsera.stockActual + cantidad
    bitacora.push(Movimiento("Entrada", pulsera, cantidad))
    actualizarAlertas()
FIN FUNCION

FUNCION actualizarAlertas()
    PARA CADA alerta EN colaAlertas.listar() HACER          // elementos eliminados del catálogo
        SI el elemento de la alerta ya no existe ENTONCES
            colaAlertas.retirar(alerta.tipo, alerta.id)
        FIN SI
    FIN PARA
    PARA CADA elemento EN pulseras y materiales HACER
        SI elemento.stock <= elemento.stockMinimo ENTONCES
            colaAlertas.encolar(Alerta(elemento))       // al final si es nueva; si ya estaba, conserva su lugar
        SINO
            colaAlertas.retirar(elemento.tipo, elemento.id)
        FIN SI
    FIN PARA
FIN FUNCION
```

(Si el profesor pide diagrama de flujo, estos mismos pasos se dibujan: inicio > validar > ciclo de verificación > ciclo de descuento > revisar alerta > fin.)

---

# PARTE B. VIDEO (aprox. 5 a 6 minutos)

**Antes de grabar:** vuelve a correr `bd/database_oracle.sql` en Database Actions (como `ADMIN`) para que los datos estén en su estado inicial. Ten abierto en IntelliJ los archivos `ListaSimple.java`, `Pila.java`, `Cola.java`, `ColaAlertas.java`, `Algoritmos.java` y `Almacen.java`.

## Parte 1. Navegación entre pantallas (mínimo 4)

1. **Login** (`/login`): mostrar la pantalla dividida. Entrar con `admin@stockstone.com` / `admin123`.
2. **Inicio:** mostrar las 4 tarjetas. Señalar "Stock bajo = 3" y "Ventas del día".
3. Menú lateral > **Inventario de pulseras:** mostrar filtros (piedra, talla, stock) y la búsqueda.
4. Menú lateral > **Materia prima:** mostrar la tabla con estados Normal / Stock bajo.
5. Menú lateral > **Ventas:** mostrar KPIs e historial.
6. Menú lateral > **Reportes:** mostrar los 4 paneles y, en "Lista crítica de reabastecimiento", el **orden** de las alertas: 1) 006, 2) 003, 3) MP-03.

Decir al recorrer: "Pasamos de una pantalla a otra desde el menú lateral".

## Parte 2. Operación que usa estructuras de datos (con datos de ejemplo)

**A. Venta bloqueada (validación):**
Ventas > `+ Registrar venta` > pulsera `003 - Pulsera Amor Suave`, cantidad 99 > Registrar. Debe aparecer: *Stock insuficiente... disponible 3, solicitado 99*. El stock no cambia.

**B. Venta correcta (Pila + TAD ColaAlertas):**
Ventas > `+ Registrar venta` > fila 1: `004 - Pulsera Calma Violeta` x 7; `+ Agregar pulsera`, fila 2: `005 - Pulsera Tierra Viva` x 1; método Efectivo. El total se calcula solo ($3,540.00). Registrar.
- Resultado: la venta nueva aparece **arriba** del historial (`push`: queda en la cima de la pila).
- Ir a Inventario de pulseras: la 004 bajó de 10 a 3 (ahora con badge ámbar) y la 005 de 15 a 14.
- Ir a Reportes: la cola crítica ahora tiene **4** elementos y la 004 quedó **al final** (entró la última). La bitácora muestra las dos salidas.

**C. Producción (descuento de materia prima + salida de la cola):**
Inventario de pulseras > botón `+` de la `006 - Pulsera Sombra Mate` > 5 unidades.
- Resultado: stock de 006 pasa de 0 a 5 (mayor a su mínimo de 3), se descuentan MP-01 (-115), MP-07 (-5) y MP-06 (-2.5) y la alerta de la 006 **sale** de la cola. Mostrarlo en Materia prima y en Reportes (la cola baja a 3).

**D. Los datos quedan en Oracle (opcional, 30 segundos):**
En Oracle Cloud, Database Actions > SQL como `ADMIN`: `SELECT * FROM venta ORDER BY fecha DESC;` muestra la venta nueva, `SELECT codigo, stock_actual FROM pulsera;` los stocks actualizados y `SELECT * FROM alerta ORDER BY posicion;` la cola de alertas en el mismo orden que la pantalla de Reportes. Reiniciar Tomcat y mostrar que todo sigue igual.

(Opcional, 20 segundos: cerrar sesión, entrar como `vendedor@stockstone.com` / `vendedor123` y mostrar que el menú no tiene Materia prima ni Reportes.)

## Parte 3. Explicación de la estructura (mostrar el código)

- **`Pila`:** "Guarda cada venta y cada movimiento. Es una pila porque cada registro nuevo es el más reciente: `push` lo pone en la cima en O(1), sin mover elementos como en un arreglo. Al recorrerla desde la cima el historial sale del más nuevo al más antiguo." Mostrar `push()` y la llamada `ventas.push(venta)` en `Almacen.registrarVenta`.
- **TAD `ColaAlertas` (sobre nuestra `Cola`):** "Guarda las alertas de stock bajo. Es una cola porque se atienden en orden de llegada: la primera que se generó es la primera de la lista. Es un TAD porque `Almacen` solo usa sus operaciones (`encolar`, `retirar`, `verSiguiente`, `listar`) y no sabe cómo está hecha por dentro." Mostrar `ColaAlertas.java` y `actualizarAlertas()` en `Almacen`.
- **`ListaSimple`:** "Guarda los catálogos de pulseras, materia prima y usuarios, que se recorren completos al listar y filtrar."
- **Algoritmos:** "En Inventario de pulseras, ordenar por precio o stock usa el ordenamiento burbuja, y buscar por código usa búsqueda binaria." Mostrar `Algoritmos.java`.

---

# PARTE C. CUMPLIMIENTO DE LAS REGLAS

| Requisito | Dónde se cumple |
|---|---|
| Portada con nombres completos | Parte A.1 (verificar nombres) |
| Nombre y descripción breve | Parte A.2 |
| Selección y justificación de estructuras (arreglos, listas, pilas o colas) | Parte A.3: lista enlazada, pila y cola (implementadas por el equipo) |
| Al menos un TAD | Parte A.4: TAD `ColaAlertas` |
| Algoritmo de ordenamiento y búsqueda binaria (integradora final) | Parte A.4.1: burbuja y búsqueda binaria |
| Al menos dos funcionalidades en pseudocódigo/diagrama | Parte A.5 |
| Video: navegación entre 4+ pantallas | Video, parte 1: 6 pantallas |
| Video: operación con estructura, ya implementada, con datos de ejemplo | Video, parte 2: venta, producción y alertas |
| Video: explicación de la estructura | Video, parte 3 |
