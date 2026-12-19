# Nébula · API de misiones y tripulaciones

Nébula organiza tripulaciones, misiones, bases y funciones a bordo. La aplicación usa Java 21, Spring Boot, Spring Security y JDBC. Puedes arrancar la API sola o empaquetar el panel de [springsecurity-front](https://github.com/JorgePallolTrigueros/springsecurity-front) en el mismo JAR.

## Arranque local con el panel

Instala un **JDK 21** y coloca los dos repositorios en carpetas contiguas. Maven busca el panel en `../springsecurity-front` durante la compilación.

```text
GitHub/
├── Springsecurityclases/
│   ├── mvnw.cmd
│   ├── pom.xml
│   └── src/
└── springsecurity-front/
    ├── index.html
    ├── nebula.css
    ├── nebula.js
    └── arte/
```

Abre PowerShell en `Springsecurityclases` y ejecuta estos comandos. El proyecto incluye el wrapper de Maven. La primera compilación requiere conexión para descargar las dependencias.

```powershell
java -version
.\mvnw.cmd clean verify -Ppanel
java -jar target/nebula-1.0.0.jar
```

En Linux y macOS sustituye `.\mvnw.cmd` por `sh ./mvnw`. Abre [http://127.0.0.1:8085/](http://127.0.0.1:8085/). El perfil de Maven `panel` incorpora la interfaz y sus ilustraciones al JAR. Spring sirve el panel y la API desde el mismo origen. Los datos se leen de la API. Vuelve a compilar el JAR tras cambiar la interfaz.

Por defecto, la aplicación crea una base **H2 en memoria** con [ocho tripulantes y tres misiones ficticias](src/main/resources/tripulacion.sql). Puedes consultar el panel y entrar como gestor con un clic para editar las fichas. Para reiniciar la muestra, detén el proceso con `Ctrl+C` y vuelve a arrancarlo.

**Mantén la demo en tu equipo y usa datos ficticios.** Cualquier persona que pueda conectarse a esta modalidad puede obtener permisos de gestión. El acceso de ejemplo está activo siempre que el perfil de Spring `mysql` esté desactivado.

### Arranque solo de la API

Puedes compilar sin el repositorio de la interfaz. Usa `clean` para retirar del paquete los recursos de compilaciones anteriores.

```powershell
.\mvnw.cmd clean verify
java -jar target/nebula-1.0.0.jar
```

La ruta raíz muestra un aviso y [`GET /api/sesion`](http://127.0.0.1:8085/api/sesion) permite comprobar el modo activo. Tanto la API sola como el panel integrado admiten H2 y MySQL.

## Datos persistentes con MySQL

**Si conservas información del proyecto anterior**, haz una copia de seguridad y prueba la migración en una base aparte. El [esquema](src/main/resources/nebula.sql) crea tablas nuevas. Revisa las referencias entre fichas y misiones, los campos privados y la correspondencia de los antiguos retratos con la galería actual. Rota las credenciales que hayan estado en el repositorio o en su historial y revoca las anteriores.

### Preparar una base nueva

Abre el cliente MySQL desde la raíz del proyecto con una cuenta de mantenimiento y ejecuta estas instrucciones.

```sql
CREATE DATABASE nebula CHARACTER SET utf8mb4;
USE nebula;
SOURCE src/main/resources/nebula.sql
```

Prepara una cuenta de conexión específica con permisos `SELECT`, `INSERT`, `UPDATE` y `DELETE` sobre `nebula.*`. El perfil [mysql](src/main/resources/application-mysql.properties) deja la inicialización de la base en manos del operador y desactiva la muestra. Para crear la primera ficha necesitarás dar de alta una base y un rol.

### Configurar la cuenta de gestión y arrancar

Define estas cinco variables en el entorno del proceso. Usa el gestor de secretos de tu instalación para las contraseñas y evita incluirlas en el código o en argumentos de línea de comandos.

| Variable | Contenido |
| --- | --- |
| `DB_URL` | URL JDBC, por ejemplo `jdbc:mysql://127.0.0.1:3306/nebula` |
| `DB_USER` | Usuario de conexión a MySQL |
| `DB_PASSWORD` | Contraseña de ese usuario |
| `NEBULA_USER` | Nombre de acceso al panel, sin espacios al principio ni al final |
| `NEBULA_PASSWORD` | Contraseña propia del gestor, de al menos 14 caracteres |

```powershell
java -jar target/nebula-1.0.0.jar --spring.profiles.active=mysql
```

Al arrancar, Spring configura una única cuenta de gestión en memoria. Comprueba que `GET /api/sesion` devuelve `"demo": false` antes de introducir datos reales. Para cambiar las credenciales del gestor, actualiza el entorno y reinicia el proceso.

En producción, sirve el panel y la API mediante **HTTPS**, por ejemplo con un proxy inverso local delante de `127.0.0.1:8085`. Activa el atributo `Secure` de la cookie con `SERVER_SERVLET_SESSION_COOKIE_SECURE=true` en el entorno del servidor HTTPS. La cookie `NEBULASESSION` usa `HttpOnly` y `SameSite=Strict`. La sesión caduca tras 30 minutos de inactividad.

## Uso de la API

### Sesión y protección CSRF

1. Solicita `GET /api/sesion`. La respuesta contiene `demo`, `usuario` y `csrf`. Conserva la cookie de sesión y envía el valor de `csrf` en la cabecera `X-CSRF-TOKEN` de cada `POST`, `PUT` y `DELETE`, incluidos el acceso y la salida.
2. En la demo usa `POST /api/demo` sin credenciales. En MySQL usa `POST /api/login` con los campos `username` y `password` en formato `application/x-www-form-urlencoded`.
3. Tras el acceso correcto (`204`), conserva la cookie actualizada y vuelve a consultar `GET /api/sesion` para obtener un token nuevo.
4. Cierra la sesión con `POST /api/logout` y el token vigente. La respuesta correcta es `204`.

### Recursos

| Petición | Resultado | Acceso |
| --- | --- | --- |
| `GET /api/equipo` | Panel con `usuarios`, `proyectos`, `direcciones` y `roles` | Público en H2, autenticado en MySQL |
| `GET /api/usuarios/{id}` | Ficha con correo, teléfono, DNI y edad | Gestor |
| `POST /api/{recurso}` | Alta con cuerpo JSON y respuesta `201` | Gestor |
| `PUT /api/{recurso}/{id}` | Sustitución completa con cuerpo JSON y respuesta `200` | Gestor |
| `DELETE /api/{recurso}/{id}` | Eliminación con respuesta `204` | Gestor |

El listado del equipo excluye los datos de contacto, el DNI y la edad. Usa uno de estos cuatro nombres como `{recurso}` y envía los campos correspondientes en el cuerpo JSON.

- En **`usuarios`**, cada ficha incluye `nombre`, `apellido`, `avatar`, `direccionId`, `rolId` y `proyectos`. Los campos privados `correo`, `telefono`, `dni` y `edad` son opcionales. Al editar, conserva los campos privados que quieras mantener y envía la lista completa de identificadores de proyectos, sin duplicados. Usa `[]` para retirar todas las asignaciones.
- En **`proyectos`**, cada misión tiene `nombre`, `descripcion`, fechas `inicio` y `fin` en formato `AAAA-MM-DD`, `progreso` entre 0 y 100 y un `planeta` que puede ser `marte`, `saturno` o `neptuno`.
- En **`direcciones`** y **`roles`**, cada base y cada función se identifica con un `nombre` único en su categoría. El rol de una ficha describe su trabajo en la misión. Cambiarlo nunca concede acceso al panel.

Al eliminar una ficha se eliminan sus asignaciones y se conservan las misiones. Si una misión, una base o un rol todavía tiene tripulantes vinculados, la API responde `409`. Reasigna a las personas afectadas antes de repetir la operación.

La galería de **ocho retratos SVG** sustituye la carga de imágenes. Cada ficha guarda en `avatar` un número del 1 al 8. El panel muestra el recurso local correspondiente, desde `arte/tripulante-1.svg` hasta `arte/tripulante-8.svg`.

## Pruebas

Los comandos `clean verify` ejecutan las [pruebas de la API](src/test/java/com/exampleSecurity/exampleSecurity). Cubren sesiones, CSRF, permisos, separación de campos privados, validaciones y cambios de asignaciones. Los informes quedan en `target/surefire-reports/`. Las pruebas del perfil MySQL usan H2 en modo de compatibilidad. Verifica el esquema y las operaciones en una instancia MySQL de prueba antes de migrar datos reales.
