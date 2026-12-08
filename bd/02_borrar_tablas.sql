-- Regresa la base de datos a su estado inicial (útil antes de grabar el video).
-- Ejecutar conectado como STOCKSTONE y después reiniciar Tomcat:
-- al arrancar, la aplicación vuelve a crear las tablas con los datos de ejemplo.

DROP TABLE alerta PURGE;
DROP TABLE movimiento PURGE;
DROP TABLE detalle_venta PURGE;
DROP TABLE venta PURGE;
DROP TABLE receta PURGE;
DROP TABLE pulsera PURGE;
DROP TABLE materia_prima PURGE;
DROP TABLE usuario PURGE;
