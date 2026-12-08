-- Ejecutar UNA sola vez conectado como SYSTEM a la PDB (XEPDB1 en XE 21c, FREEPDB1 en Free 23ai).
-- En SQL Developer: conexión SYSTEM con "Nombre del servicio" = XEPDB1, luego F5.
-- Crea el esquema STOCKSTONE que usa la aplicación (ver src/main/resources/bd.properties).

CREATE USER stockstone IDENTIFIED BY stockstone
    DEFAULT TABLESPACE users
    QUOTA UNLIMITED ON users;

GRANT CREATE SESSION, CREATE TABLE TO stockstone;
