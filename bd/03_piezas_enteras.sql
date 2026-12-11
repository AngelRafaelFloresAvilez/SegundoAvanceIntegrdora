-- Agrega a una base que YA existe la regla de que lo que se mide en piezas no lleve decimales.
-- (Las bases nuevas ya la traen en database_oracle.sql / stockstone.sql.)
-- Ejecutar una sola vez en Oracle Cloud (Database Actions > SQL) conectado como ADMIN.
-- Si falla con ORA-02293, hay algún material en piezas con decimales: esta consulta lo muestra:
--   SELECT id, nombre, cantidad_disponible, stock_minimo FROM materia_prima
--   WHERE unidad_medida = 'piezas' AND (cantidad_disponible <> TRUNC(cantidad_disponible) OR stock_minimo <> TRUNC(stock_minimo));

ALTER TABLE materia_prima ADD CONSTRAINT ck_mp_piezas_enteras CHECK (unidad_medida <> 'piezas'
    OR (cantidad_disponible = TRUNC(cantidad_disponible) AND stock_minimo = TRUNC(stock_minimo)));
