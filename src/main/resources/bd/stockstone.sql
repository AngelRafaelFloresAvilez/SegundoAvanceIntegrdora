-- =====================================================================
-- Stock Stone - Esquema y datos de ejemplo para Oracle (XE 21c / Free 23ai)
--
-- La aplicación ejecuta este script sola la primera vez que arranca
-- (si la tabla USUARIO no existe en el esquema configurado en bd.properties).
-- También se puede ejecutar a mano en SQL Developer (F5, "Ejecutar script")
-- conectado como el usuario STOCKSTONE.
--
-- Las fechas de las ventas de ejemplo son relativas al día de hoy
-- (CURRENT_DATE / LOCALTIMESTAMP usan la zona horaria de la sesión,
-- que el driver JDBC toma de la computadora donde corre Tomcat).
-- =====================================================================

CREATE TABLE usuario (
    id        VARCHAR2(10 CHAR)  PRIMARY KEY,
    nombre    VARCHAR2(80 CHAR)  NOT NULL,
    correo    VARCHAR2(120 CHAR) NOT NULL UNIQUE,
    password  VARCHAR2(100 CHAR) NOT NULL,
    rol       VARCHAR2(20 CHAR)  NOT NULL CHECK (rol IN ('Administrador', 'Vendedor'))
);

CREATE TABLE materia_prima (
    id                   VARCHAR2(10 CHAR)  PRIMARY KEY,
    orden                NUMBER(10)         NOT NULL,
    nombre               VARCHAR2(100 CHAR) NOT NULL,
    categoria            VARCHAR2(30 CHAR)  NOT NULL,
    cantidad_disponible  NUMBER(12,2)       DEFAULT 0 NOT NULL CHECK (cantidad_disponible >= 0),
    unidad_medida        VARCHAR2(10 CHAR)  NOT NULL,
    stock_minimo         NUMBER(12,2)       DEFAULT 0 NOT NULL CHECK (stock_minimo >= 0)
);

CREATE TABLE pulsera (
    codigo        VARCHAR2(10 CHAR)  PRIMARY KEY,
    orden         NUMBER(10)         NOT NULL,
    nombre        VARCHAR2(100 CHAR) NOT NULL,
    tipo_piedra   VARCHAR2(50 CHAR)  NOT NULL,
    diseno        VARCHAR2(30 CHAR),
    talla         VARCHAR2(15 CHAR)  NOT NULL,
    descripcion   VARCHAR2(400 CHAR),
    precio_venta  NUMBER(10,2)       DEFAULT 0 NOT NULL CHECK (precio_venta >= 0),
    stock_actual  NUMBER(10)         DEFAULT 0 NOT NULL CHECK (stock_actual >= 0),
    stock_minimo  NUMBER(10)         DEFAULT 0 NOT NULL CHECK (stock_minimo >= 0)
);

-- Receta de una pulsera: cuánta materia prima consume cada pieza producida
CREATE TABLE receta (
    codigo_pulsera  VARCHAR2(10 CHAR) NOT NULL REFERENCES pulsera (codigo) ON DELETE CASCADE,
    renglon         NUMBER(3)         NOT NULL,
    id_material     VARCHAR2(10 CHAR) NOT NULL REFERENCES materia_prima (id),
    cantidad        NUMBER(10,2)      NOT NULL CHECK (cantidad > 0),
    PRIMARY KEY (codigo_pulsera, renglon)
);

CREATE TABLE venta (
    id           VARCHAR2(10 CHAR) PRIMARY KEY,
    fecha        TIMESTAMP         NOT NULL,
    metodo_pago  VARCHAR2(20 CHAR) NOT NULL,
    usuario_id   VARCHAR2(10 CHAR) NOT NULL REFERENCES usuario (id),
    CONSTRAINT ck_venta_metodo CHECK (metodo_pago IN ('Efectivo', 'Tarjeta', 'Transferencia'))
);

-- El detalle guarda una copia del nombre, piedra y precio al momento de la venta,
-- por eso no tiene llave foránea a PULSERA (la pulsera puede darse de baja después).
CREATE TABLE detalle_venta (
    venta_id         VARCHAR2(10 CHAR)  NOT NULL REFERENCES venta (id) ON DELETE CASCADE,
    renglon          NUMBER(3)          NOT NULL,
    codigo_pulsera   VARCHAR2(10 CHAR)  NOT NULL,
    nombre_pulsera   VARCHAR2(100 CHAR) NOT NULL,
    tipo_piedra      VARCHAR2(50 CHAR)  NOT NULL,
    cantidad         NUMBER(10)         NOT NULL CHECK (cantidad > 0),
    precio_unitario  NUMBER(10,2)       NOT NULL,
    PRIMARY KEY (venta_id, renglon)
);

-- Bitácora de movimientos de inventario (se carga en la ListaCronologica)
CREATE TABLE movimiento (
    id          NUMBER(12)         PRIMARY KEY,
    fecha       TIMESTAMP          NOT NULL,
    tipo        VARCHAR2(10 CHAR)  NOT NULL CHECK (tipo IN ('Entrada', 'Salida')),
    categoria   VARCHAR2(20 CHAR)  NOT NULL,
    referencia  VARCHAR2(10 CHAR)  NOT NULL,
    detalle     VARCHAR2(200 CHAR),
    cantidad    NUMBER(12,2)       NOT NULL,
    usuario     VARCHAR2(80 CHAR)  NOT NULL
);

-- Contenido de la cola de alertas, en orden de llegada (POSICION 1 = frente de la cola)
CREATE TABLE alerta (
    tipo         VARCHAR2(20 CHAR)  NOT NULL,
    id_elemento  VARCHAR2(10 CHAR)  NOT NULL,
    posicion     NUMBER(5)          NOT NULL,
    nombre       VARCHAR2(100 CHAR) NOT NULL,
    actual       NUMBER(12,2)       NOT NULL,
    minimo       NUMBER(12,2)       NOT NULL,
    PRIMARY KEY (tipo, id_elemento)
);

-- ------------------------------ Datos ------------------------------

-- Contraseñas cifradas con PBKDF2-SHA256 (clase Contrasenas): admin123 y vendedor123
INSERT INTO usuario VALUES ('U-01', 'Administrador', 'admin@stockstone.com', 'pbkdf2$120000$vG9SivJtRUGkfJZ8UJT+/Q==$P5jexj5J2EIyEEmOa82zA102L/5DnfwN0Lh0Cy++GAk=', 'Administrador');
INSERT INTO usuario VALUES ('U-02', 'Vendedor', 'vendedor@stockstone.com', 'pbkdf2$120000$q1aSLPjl8k+BRqKVnKyfOQ==$rDi5r07eBfGAlkACgxw3qw9PSpeDMTv0L6QYUIsF8HE=', 'Vendedor');

INSERT INTO materia_prima VALUES ('MP-01', 1, 'Cuenta Ónix Mate 8mm', 'Piedra/Cuenta', 500, 'piezas', 100);
INSERT INTO materia_prima VALUES ('MP-02', 2, 'Cuenta Obsidiana 8mm', 'Piedra/Cuenta', 400, 'piezas', 100);
INSERT INTO materia_prima VALUES ('MP-03', 3, 'Cuenta Cuarzo Rosa 8mm', 'Piedra/Cuenta', 90, 'piezas', 100);
INSERT INTO materia_prima VALUES ('MP-04', 4, 'Cuenta Amatista 8mm', 'Piedra/Cuenta', 300, 'piezas', 100);
INSERT INTO materia_prima VALUES ('MP-05', 5, 'Cuenta Ágata 8mm', 'Piedra/Cuenta', 250, 'piezas', 80);
INSERT INTO materia_prima VALUES ('MP-06', 6, 'Hilo elástico 0.8mm', 'Hilo/Elástico', 60, 'metros', 15);
INSERT INTO materia_prima VALUES ('MP-07', 7, 'Dije plata', 'Dije/Herraje', 18, 'piezas', 10);
INSERT INTO materia_prima VALUES ('MP-08', 8, 'Bolsa de empaque', 'Empaque', 40, 'piezas', 20);

INSERT INTO pulsera VALUES ('001', 1, 'Pulsera Energía Oscura', 'Ónix mate', 'Clásico', 'M', 'Ónix mate de 8mm con elástico reforzado', 350, 12, 5);
INSERT INTO pulsera VALUES ('002', 2, 'Pulsera Noche Profunda', 'Obsidiana', 'Trenzado', 'L', 'Obsidiana con acabado trenzado', 420, 8, 4);
INSERT INTO pulsera VALUES ('003', 3, 'Pulsera Amor Suave', 'Cuarzo rosa', 'Clásico', 'S', 'Cuarzo rosa para uso diario', 380, 3, 5);
INSERT INTO pulsera VALUES ('004', 4, 'Pulsera Calma Violeta', 'Amatista', 'Con dije', 'M', 'Amatista con dije de plata', 450, 10, 4);
INSERT INTO pulsera VALUES ('005', 5, 'Pulsera Tierra Viva', 'Ágata', 'Clásico', 'L', 'Ágata natural en tonos tierra', 390, 15, 5);
INSERT INTO pulsera VALUES ('006', 6, 'Pulsera Sombra Mate', 'Ónix mate', 'Con dije', 'L', 'Ónix mate con dije de plata', 410, 0, 3);
INSERT INTO pulsera VALUES ('007', 7, 'Pulsera Aurora', 'Cuarzo rosa', 'Ajustable', 'Ajustable', 'Cuarzo rosa con cierre ajustable', 360, 9, 4);
INSERT INTO pulsera VALUES ('008', 8, 'Pulsera Eclipse', 'Obsidiana', 'Trenzado', 'M', 'Obsidiana trenzada talla mediana', 400, 7, 4);

INSERT INTO receta VALUES ('001', 1, 'MP-01', 21);
INSERT INTO receta VALUES ('001', 2, 'MP-06', 0.5);
INSERT INTO receta VALUES ('002', 1, 'MP-02', 23);
INSERT INTO receta VALUES ('002', 2, 'MP-06', 0.5);
INSERT INTO receta VALUES ('003', 1, 'MP-03', 19);
INSERT INTO receta VALUES ('003', 2, 'MP-06', 0.5);
INSERT INTO receta VALUES ('004', 1, 'MP-04', 21);
INSERT INTO receta VALUES ('004', 2, 'MP-07', 1);
INSERT INTO receta VALUES ('004', 3, 'MP-06', 0.5);
INSERT INTO receta VALUES ('005', 1, 'MP-05', 23);
INSERT INTO receta VALUES ('005', 2, 'MP-06', 0.5);
INSERT INTO receta VALUES ('006', 1, 'MP-01', 23);
INSERT INTO receta VALUES ('006', 2, 'MP-07', 1);
INSERT INTO receta VALUES ('006', 3, 'MP-06', 0.5);
INSERT INTO receta VALUES ('007', 1, 'MP-03', 20);
INSERT INTO receta VALUES ('007', 2, 'MP-06', 0.5);
INSERT INTO receta VALUES ('008', 1, 'MP-02', 21);
INSERT INTO receta VALUES ('008', 2, 'MP-06', 0.5);

-- Ventas de ejemplo (fechas relativas a hoy)
INSERT INTO venta VALUES ('V-001', CAST(TRUNC(CURRENT_DATE) - 25 + 11/24 + 20/1440 AS TIMESTAMP), 'Efectivo', 'U-02');
INSERT INTO venta VALUES ('V-002', CAST(TRUNC(CURRENT_DATE) - 18 + 16/24 + 5/1440 AS TIMESTAMP), 'Tarjeta', 'U-01');
INSERT INTO venta VALUES ('V-003', CAST(TRUNC(CURRENT_DATE) - 12 + 12/24 + 40/1440 AS TIMESTAMP), 'Transferencia', 'U-02');
INSERT INTO venta VALUES ('V-004', CAST(TRUNC(CURRENT_DATE) - 9 + 10/24 + 15/1440 AS TIMESTAMP), 'Efectivo', 'U-02');
INSERT INTO venta VALUES ('V-005', CAST(TRUNC(CURRENT_DATE) - 6 + 17/24 + 30/1440 AS TIMESTAMP), 'Tarjeta', 'U-01');
INSERT INTO venta VALUES ('V-006', CAST(TRUNC(CURRENT_DATE) - 4 + 13/24 + 10/1440 AS TIMESTAMP), 'Efectivo', 'U-02');
INSERT INTO venta VALUES ('V-007', CAST(TRUNC(CURRENT_DATE) - 2 + 15/24 + 45/1440 AS TIMESTAMP), 'Efectivo', 'U-02');
INSERT INTO venta VALUES ('V-008', CAST(TRUNC(CURRENT_DATE) - 1 + 11/24 AS TIMESTAMP), 'Tarjeta', 'U-01');
INSERT INTO venta VALUES ('V-009', LOCALTIMESTAMP - INTERVAL '40' MINUTE, 'Efectivo', 'U-02');
INSERT INTO venta VALUES ('V-010', LOCALTIMESTAMP - INTERVAL '10' MINUTE, 'Tarjeta', 'U-01');

INSERT INTO detalle_venta VALUES ('V-001', 1, '001', 'Pulsera Energía Oscura', 'Ónix mate', 2, 350);
INSERT INTO detalle_venta VALUES ('V-001', 2, '003', 'Pulsera Amor Suave', 'Cuarzo rosa', 1, 380);
INSERT INTO detalle_venta VALUES ('V-002', 1, '004', 'Pulsera Calma Violeta', 'Amatista', 1, 450);
INSERT INTO detalle_venta VALUES ('V-002', 2, '005', 'Pulsera Tierra Viva', 'Ágata', 2, 390);
INSERT INTO detalle_venta VALUES ('V-003', 1, '002', 'Pulsera Noche Profunda', 'Obsidiana', 1, 420);
INSERT INTO detalle_venta VALUES ('V-003', 2, '007', 'Pulsera Aurora', 'Cuarzo rosa', 2, 360);
INSERT INTO detalle_venta VALUES ('V-004', 1, '001', 'Pulsera Energía Oscura', 'Ónix mate', 3, 350);
INSERT INTO detalle_venta VALUES ('V-005', 1, '005', 'Pulsera Tierra Viva', 'Ágata', 1, 390);
INSERT INTO detalle_venta VALUES ('V-005', 2, '008', 'Pulsera Eclipse', 'Obsidiana', 1, 400);
INSERT INTO detalle_venta VALUES ('V-005', 3, '006', 'Pulsera Sombra Mate', 'Ónix mate', 2, 410);
INSERT INTO detalle_venta VALUES ('V-006', 1, '003', 'Pulsera Amor Suave', 'Cuarzo rosa', 2, 380);
INSERT INTO detalle_venta VALUES ('V-006', 2, '007', 'Pulsera Aurora', 'Cuarzo rosa', 1, 360);
INSERT INTO detalle_venta VALUES ('V-007', 1, '001', 'Pulsera Energía Oscura', 'Ónix mate', 2, 350);
INSERT INTO detalle_venta VALUES ('V-007', 2, '004', 'Pulsera Calma Violeta', 'Amatista', 2, 450);
INSERT INTO detalle_venta VALUES ('V-008', 1, '002', 'Pulsera Noche Profunda', 'Obsidiana', 2, 420);
INSERT INTO detalle_venta VALUES ('V-008', 2, '008', 'Pulsera Eclipse', 'Obsidiana', 1, 400);
INSERT INTO detalle_venta VALUES ('V-009', 1, '001', 'Pulsera Energía Oscura', 'Ónix mate', 1, 350);
INSERT INTO detalle_venta VALUES ('V-009', 2, '005', 'Pulsera Tierra Viva', 'Ágata', 1, 390);
INSERT INTO detalle_venta VALUES ('V-010', 1, '004', 'Pulsera Calma Violeta', 'Amatista', 1, 450);
INSERT INTO detalle_venta VALUES ('V-010', 2, '007', 'Pulsera Aurora', 'Cuarzo rosa', 1, 360);

-- Bitácora: una salida por cada renglón de las ventas de ejemplo, en orden cronológico
INSERT INTO movimiento (id, fecha, tipo, categoria, referencia, detalle, cantidad, usuario)
    SELECT ROW_NUMBER() OVER (ORDER BY v.fecha, d.venta_id, d.renglon),
           v.fecha, 'Salida', 'Pulsera', d.codigo_pulsera, 'Venta ' || v.id, d.cantidad, u.nombre
      FROM detalle_venta d
      JOIN venta v ON v.id = d.venta_id
      JOIN usuario u ON u.id = v.usuario_id;

-- La tabla ALERTA empieza vacía: al arrancar, la aplicación revisa existencias,
-- llena la ColaAlertas y guarda su contenido aquí.

COMMIT;
