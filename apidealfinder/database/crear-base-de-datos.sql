-- Base de datos y usuario para la API, si MySQL está instalado en el equipo.
-- Ejecutar con el administrador de MySQL:
--     cmd / Linux / macOS:  mysql -u root -p < database/crear-base-de-datos.sql
--     PowerShell:           Get-Content database\crear-base-de-datos.sql | mysql -u root -p
--     MySQL Workbench:      abrir este fichero y pulsar el rayo (ejecutar todo)
-- Es opcional: la API también crea la base sola si se conecta con un usuario que pueda hacerlo (p. ej. root).
-- Solo se crea la base y el usuario: las tablas las crea la propia API al arrancar
-- (spring.jpa.hibernate.ddl-auto=update).
--
-- Usuario y contraseña de desarrollo. En un servidor real, cambiarlos.

CREATE DATABASE IF NOT EXISTS dealfinder CHARACTER SET utf8mb4;

CREATE USER IF NOT EXISTS 'dealfinder'@'%' IDENTIFIED BY 'dealfinder';
GRANT ALL PRIVILEGES ON dealfinder.* TO 'dealfinder'@'%';
FLUSH PRIVILEGES;

-- Para empezar de cero durante las pruebas (borra todos los datos; la API vuelve a crear las tablas al arrancar):
-- DROP DATABASE dealfinder;
-- CREATE DATABASE dealfinder CHARACTER SET utf8mb4;
