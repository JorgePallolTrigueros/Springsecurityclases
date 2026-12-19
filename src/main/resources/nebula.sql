-- Nébula. Las funciones de la misión (rol) son independientes de los permisos de la web.
CREATE TABLE direccion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL UNIQUE,
    CHECK (CHAR_LENGTH(TRIM(nombre)) > 0)
);

CREATE TABLE rol (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL UNIQUE,
    CHECK (CHAR_LENGTH(TRIM(nombre)) > 0)
);

CREATE TABLE proyecto (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL,
    descripcion VARCHAR(350) NOT NULL,
    inicio DATE NOT NULL,
    fin DATE NOT NULL,
    progreso INT NOT NULL,
    planeta VARCHAR(10) NOT NULL,
    CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    CHECK (CHAR_LENGTH(TRIM(descripcion)) > 0),
    CHECK (fin >= inicio),
    CHECK (progreso BETWEEN 0 AND 100),
    CHECK (planeta IN ('marte', 'saturno', 'neptuno'))
);

CREATE TABLE usuario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL,
    apellido VARCHAR(50) NOT NULL,
    avatar INT NOT NULL,
    id_direccion BIGINT NOT NULL,
    id_rol BIGINT NOT NULL,
    correo VARCHAR(100),
    telefono VARCHAR(20),
    dni VARCHAR(20),
    edad INT,
    CHECK (CHAR_LENGTH(TRIM(nombre)) > 0),
    CHECK (CHAR_LENGTH(TRIM(apellido)) > 0),
    CHECK (avatar BETWEEN 1 AND 8),
    CHECK (edad BETWEEN 0 AND 130),
    FOREIGN KEY (id_direccion) REFERENCES direccion(id) ON DELETE RESTRICT,
    FOREIGN KEY (id_rol) REFERENCES rol(id) ON DELETE RESTRICT
);

CREATE TABLE usuario_proyecto (
    id_usuario BIGINT NOT NULL,
    id_proyecto BIGINT NOT NULL,
    PRIMARY KEY (id_usuario, id_proyecto),
    FOREIGN KEY (id_usuario) REFERENCES usuario(id) ON DELETE CASCADE,
    FOREIGN KEY (id_proyecto) REFERENCES proyecto(id) ON DELETE RESTRICT
);
