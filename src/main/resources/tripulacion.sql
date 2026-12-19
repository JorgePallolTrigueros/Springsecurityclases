-- Datos ficticios para H2. No se cargan en el perfil mysql.
INSERT INTO direccion (nombre) VALUES
    ('Tenerife'),
    ('Atacama'),
    ('Svalbard');
INSERT INTO rol (nombre) VALUES
    ('Comandante'),
    ('Piloto'),
    ('Ingeniería'),
    ('Astrofísica'),
    ('Geología'),
    ('Medicina');
INSERT INTO proyecto (nombre, descripcion, inicio, fin, progreso, planeta) VALUES
    ('Horizonte rojo', 'Cartografiar los cañones de Marte y elegir un lugar para la primera estación de superficie.', '2026-03-16', '2027-06-20', 68, 'marte'),
    ('Anillos de hielo', 'Cruzar la sombra de Saturno para medir cómo se distribuyen los cristales de hielo en sus anillos.', '2026-08-03', '2028-07-14', 35, 'saturno'),
    ('Azul profundo', 'Seguir una tormenta sobre Neptuno y construir un mapa de los vientos de su atmósfera.', '2026-11-12', '2029-04-02', 12, 'neptuno');
INSERT INTO usuario (nombre, apellido, avatar, id_direccion, id_rol) VALUES
    ('Vega', 'Sol', 1, 1, 1),
    ('Leo', 'Vidal', 2, 2, 2),
    ('Nora', 'Kim', 3, 1, 3),
    ('Teo', 'Santos', 4, 3, 4),
    ('Alba', 'Ríos', 5, 2, 5),
    ('Ian', 'Costa', 6, 3, 1),
    ('Lía', 'Mora', 7, 1, 6),
    ('Dani', 'Cruz', 8, 2, 3);
INSERT INTO usuario_proyecto (id_usuario, id_proyecto) VALUES
    (1, 1),
    (2, 1),
    (2, 3),
    (3, 1),
    (3, 2),
    (4, 2),
    (5, 1),
    (6, 2),
    (6, 3),
    (7, 2),
    (7, 3),
    (8, 3);
