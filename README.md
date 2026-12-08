# Stock Stone - Segundo avance

Sistema de control de inventario y ventas para pulseras artesanales.
Proyecto Jakarta EE (Servlets + JSP + JSTL), Maven, Java 21, Tomcat 10.1, base de datos Oracle (JDBC, driver `ojdbc11`).

## Cuentas de prueba

| Rol           | Correo                    | Contraseña    |
|---------------|---------------------------|---------------|
| Administrador | admin@stockstone.com      | admin123      |
| Vendedor      | vendedor@stockstone.com   | vendedor123   |

## Base de datos Oracle (hacer una vez)

1. Instala Oracle Database **XE 21c** (Windows) u **Oracle Free 23ai**, y SQL Developer.
2. En SQL Developer conéctate como `SYSTEM` a la PDB (servicio `XEPDB1` en XE 21c, `FREEPDB1` en Free 23ai) y ejecuta `bd/01_crear_usuario.sql` (F5). Crea el usuario `stockstone` / `stockstone`.
3. Revisa `src/main/resources/bd.properties`. Por defecto apunta a `jdbc:oracle:thin:@//localhost:1521/XEPDB1`; si usas Oracle Free cambia `XEPDB1` por `FREEPDB1`.
   También se puede cambiar sin tocar el archivo con las variables de entorno `STOCKSTONE_BD_URL`, `STOCKSTONE_BD_USUARIO` y `STOCKSTONE_BD_PASSWORD`.
4. No hace falta crear tablas: la primera vez que arranca, la aplicación ejecuta `src/main/resources/bd/stockstone.sql` (tablas + datos de ejemplo). Ese mismo script se puede correr a mano en SQL Developer conectado como `stockstone`.

Si Oracle no está prendido o los datos de conexión están mal, la pantalla de login muestra el error de conexión.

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

Los datos se guardan en Oracle. Al arrancar, `Almacen` los lee (clase `Repositorio`) y llena las estructuras propias:
catálogos en `ListaSimple`, ventas y bitácora en `Pila`, alertas en el TAD `ColaAlertas`. Todas las pantallas trabajan sobre esas estructuras.
Cada operación (venta, producción, alta, edición, baja, reabastecimiento) se guarda en Oracle en una sola transacción,
junto con sus movimientos de bitácora y el contenido de la cola de alertas (tabla `ALERTA`, con la posición de cada alerta en la cola).
Si Oracle rechaza el cambio, se deshace y las estructuras se vuelven a cargar desde la base de datos.

Tablas: `USUARIO`, `PULSERA`, `RECETA`, `MATERIA_PRIMA`, `VENTA`, `DETALLE_VENTA`, `MOVIMIENTO`, `ALERTA`.

**Volver a los datos de ejemplo** (por ejemplo antes de grabar el video): ejecuta `bd/02_borrar_tablas.sql` conectado como `stockstone`
y reinicia Tomcat; la aplicación vuelve a crear las tablas con los datos iniciales.

**En Mac con VS Code:** la tarea *Stock Stone: correr* (`Cmd+Shift+B`) prende Oracle Free en Docker (contenedor `stockstone-oracle`),
compila y arranca Tomcat 10.1 en `http://localhost:8080/` (ver `.vscode/correr-mac.sh`).

## Estructura

```
src/main/java/com/proyecto
  modelo/        Pulsera, MateriaPrima, Venta, DetalleVenta, Usuario, Insumo, Movimiento, Alerta, FilaReporte
  estructuras/   Nodo, ListaSimple (lista enlazada), Pila y Cola (implementaciones propias) + TAD ColaAlertas
  servicio/      Almacen (reglas de negocio y estructuras), Algoritmos (burbuja y búsqueda binaria), NegocioException,
                 BaseDatos (conexión a Oracle y creación de tablas), Repositorio (consultas JDBC)
  servlet/       BaseServlet, InicioListener, Login, Logout, Dashboard, Pulseras, MateriaPrima, Ventas, Reportes
  filtro/        AutenticacionFilter (sesión y permisos por rol)
src/main/resources
  bd.properties        URL, usuario y contraseña de Oracle
  bd/stockstone.sql    tablas y datos de ejemplo
bd/
  01_crear_usuario.sql   crea el usuario STOCKSTONE (como SYSTEM)
  02_borrar_tablas.sql   regresa a los datos de ejemplo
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
- Producción: la pulsera debe tener receta (`MP-01:21, MP-06:0.5`); verifica y descuenta materia prima, y si falta no hace nada y avisa cuál. Máximo 10,000 piezas por operación.
- Alertas: cuando `stock <= stockMinimo` (pulsera o insumo) entra al final de la cola de alertas; mientras siga bajo conserva su lugar y, cuando se repone, sale de ella. La más antigua queda al frente ("Siguiente en atender" en Reportes). El contador del Dashboard y de la campana sale de esa cola.
- Una materia prima usada en una receta no se puede eliminar.
- Solo se puede dar de baja una pulsera sin stock, o un material sin existencias.
- No puede haber dos pulseras ni dos materiales con el mismo nombre, ni un material repetido dentro de una receta.
- Validaciones de captura (en el servidor y en los formularios): precio mayor a 0; números sin NaN/infinito y con máximo 2 decimales;
  lo que se mide en piezas no admite decimales; largo máximo de cada texto igual al de su columna en Oracle;
  códigos e ID solo con letras, números y guiones (máximo 10).
- Login: correo y contraseña obligatorios, formato de correo válido y largo máximo; después de 5 intentos fallidos
  el correo queda bloqueado 5 minutos (clase `ControlIntentos`) y el mensaje avisa cuántos intentos quedan.
- Todos los formularios POST llevan un token CSRF de la sesión (lo revisa `AutenticacionFilter`); sin él se rechazan.
- Nombres de pulsera y material: deben tener letras y solo admiten letras, números, espacios y `. , - ' ( ) / # &`;
  el tipo de piedra solo letras y espacios; los espacios repetidos se juntan al guardar.
- Ventas (administrador y vendedor): cada renglón con pulsera y cantidad entera dentro del stock, sin pulseras repetidas,
  máximo 20 renglones. Cada formulario trae un folio de un solo uso, así un doble clic o recargar la página no registra la venta dos veces.
- Los formularios validan en el navegador antes de enviar (`js/app.js`) y el servidor vuelve a validar todo.
- Reportes: botón **Descargar PDF** (`/reportes/pdf?dias=7|30|0`, solo administrador) con resumen, top de pulseras,
  ventas por piedra, valuación, lista crítica en orden de la cola, ventas del periodo y bitácora (clase `ReportePdf`, librería OpenPDF).
- Contraseñas: se guardan cifradas con PBKDF2-SHA256 y sal aleatoria (clase `Contrasenas`), nunca en texto plano.
  Si la base se creó antes de este cambio, al arrancar se cifran solas.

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
