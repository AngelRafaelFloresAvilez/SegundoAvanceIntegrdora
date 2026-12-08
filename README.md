# Stock Stone - Segundo avance

Sistema de control de inventario y ventas para pulseras artesanales.
Proyecto Jakarta EE (Servlets + JSP + JSTL), Maven, Java 21, Tomcat 10.1.

## Cuentas de prueba

| Rol           | Correo                    | Contraseña    |
|---------------|---------------------------|---------------|
| Administrador | admin@stockstone.com      | admin123      |
| Vendedor      | vendedor@stockstone.com   | vendedor123   |

## Cómo importarlo y ejecutarlo en IntelliJ IDEA

1. Descomprime la carpeta `SegundoAvanceIntegrdora` en `Documents\SISTEMA`.
2. En IntelliJ: **File > Open**, selecciona la carpeta `SegundoAvanceIntegrdora` (o su `pom.xml`) y elige **Open as Project**.
   La primera vez Maven descarga las dependencias (necesita internet). Espera a que termine.
3. Verifica el JDK: **File > Project Structure > Project > SDK = 21**.
4. Crea la configuración de ejecución: **Run > Edit Configurations > + > Tomcat Server > Local**.
   - **Application server:** Tomcat 10.1.57 (debe ser 10.x; Tomcat 9 no funciona con `jakarta.*`).
   - Pestaña **Deployment > + > Artifact > `SegundoAvanceIntegrdora:war exploded`**.
   - **Application context:** `/`
   - Pestaña **Server:** URL `http://localhost:8080/`
5. Presiona **Run**. Se abre el navegador en el login.

Si el artifact `war exploded` no aparece: **File > Project Structure > Artifacts > + > Web Application: Exploded > From Modules** y selecciona el módulo del proyecto.

Alternativa sin IntelliJ: `mvn clean package` y copiar `target/SegundoAvanceIntegrdora-1.0-SNAPSHOT.war` a `webapps/` de Tomcat 10.1.

## Datos

Los datos viven en memoria (lista enlazada, pila y cola propias) y se cargan con datos de ejemplo al arrancar.
Al reiniciar Tomcat vuelven al estado inicial, lo que sirve para repetir la demostración del video.

## Estructura

```
src/main/java/com/proyecto
  modelo/        Pulsera, MateriaPrima, Venta, DetalleVenta, Usuario, Insumo, Movimiento, Alerta, FilaReporte
  estructuras/   Nodo, ListaSimple (lista enlazada), Pila y Cola (implementaciones propias) + TAD ColaAlertas
  servicio/      Almacen (reglas de negocio y datos), Algoritmos (burbuja y búsqueda binaria), NegocioException
  servlet/       BaseServlet, InicioListener, Login, Logout, Dashboard, Pulseras, MateriaPrima, Ventas, Reportes
  filtro/        AutenticacionFilter (sesión y permisos por rol)
src/main/webapp
  css/estilos.css, js/app.js, index.jsp
  WEB-INF/vistas/  login, inicio, pulseras, materia-prima, ventas, reportes (+ fragmentos)
```

## Pantallas y permisos

| Pantalla              | URL            | Administrador | Vendedor                       |
|-----------------------|----------------|---------------|--------------------------------|
| Login                 | /login         | si            | si                             |
| Inicio                | /inicio        | todo          | sin "Valor inventario"         |
| Inventario de pulseras| /pulseras      | CRUD + producción | solo consulta              |
| Materia prima         | /materia-prima | CRUD + reabastecer | sin acceso                |
| Ventas                | /ventas        | todo          | registrar y ver historial (sin KPIs) |
| Reportes              | /reportes      | si            | sin acceso                     |

## Reglas de negocio implementadas

- Venta: valida `stockActual >= cantidad` por pulsera; si no alcanza, bloquea la venta con mensaje. Si alcanza, descuenta, guarda la venta y registra la bitácora.
- Producción: si la pulsera tiene receta (`MP-01:21, MP-06:0.5`), verifica y descuenta materia prima; si falta, no hace nada y avisa cuál.
- Alertas: cuando `stock <= stockMinimo` (pulsera o insumo) entra al final de la cola de alertas; mientras siga bajo conserva su lugar y, cuando se repone, sale de ella. La más antigua queda al frente ("Siguiente en atender" en Reportes). El contador del Dashboard y de la campana sale de esa cola.
- Una materia prima usada en una receta no se puede eliminar.

## Estructuras de datos

Todas están implementadas a mano en `com.proyecto.estructuras` con nodos enlazados (`Nodo<T>`), sin usar las colecciones de Java.

| Estructura       | Dónde (`Almacen`)                             | Para qué                                                    |
|------------------|-----------------------------------------------|-------------------------------------------------------------|
| `ListaSimple<T>` | usuarios, pulseras, materia prima y recetas   | Catálogos: recorrer, buscar, insertar y eliminar            |
| `Pila<T>`        | historial de ventas y bitácora de movimientos | LIFO: lo más reciente queda en la cima y se muestra primero |
| `Cola<T>`        | alertas de stock bajo (dentro del TAD `ColaAlertas`) | FIFO: la alerta más antigua es la primera a atender         |

## Algoritmos

| Algoritmo            | Dónde                                         | Para qué                                                     |
|----------------------|-----------------------------------------------|--------------------------------------------------------------|
| Ordenamiento burbuja | `Algoritmos.ordenarPulseras` / `ordenarFilas` | Ordenar pulseras (código, nombre, precio, stock) y reportes  |
| Búsqueda binaria     | `Algoritmos.busquedaBinaria`                  | Buscar una pulsera por código en el arreglo ya ordenado      |

## Tipo Abstracto de Datos (TAD)

`ColaAlertas` (`com.proyecto.estructuras`) es el TAD de las alertas de stock bajo. `Almacen` solo usa sus operaciones
(`encolar`, `verSiguiente`, `atender`, `retirar`, `contiene`, `listar`, `tamanio`, `estaVacia`); la representación interna,
una `Cola<Alerta>` propia, queda oculta. `encolar` no repite alertas: si el elemento ya tenía una, actualiza sus cantidades
y conserva su lugar en la fila.
