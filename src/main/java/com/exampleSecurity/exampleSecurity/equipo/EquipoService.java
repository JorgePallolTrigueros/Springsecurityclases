package com.exampleSecurity.exampleSecurity.equipo;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class EquipoService {
    private final JdbcClient db;

    public EquipoService(JdbcClient db) {
        this.db = db;
    }

    // El panel público y la ficha privada tienen proyecciones independientes.
    public record Miembro(long id, String nombre, String apellido, int avatar, long direccionId,
                          long rolId, List<Long> proyectos) {}
    public record Ficha(long id, String nombre, String apellido, int avatar, long direccionId, long rolId,
                        List<Long> proyectos, String correo, String telefono, String dni, Integer edad) {}
    public record Mision(long id, String nombre, String descripcion, LocalDate inicio, LocalDate fin,
                         int progreso, String planeta) {}
    public record Opcion(long id, String nombre) {}
    public record Panel(List<Miembro> usuarios, List<Mision> proyectos, List<Opcion> direcciones, List<Opcion> roles) {}

    @Transactional(readOnly = true)
    public Panel panel() {
        var asociaciones = new HashMap<Long, List<Long>>();
        db.sql("SELECT id_usuario, id_proyecto FROM usuario_proyecto ORDER BY id_usuario, id_proyecto")
                .query(rs -> {
                    asociaciones.computeIfAbsent(rs.getLong("id_usuario"), clave -> new ArrayList<>())
                            .add(rs.getLong("id_proyecto"));
                });
        var usuarios = db.sql("SELECT id, nombre, apellido, avatar, id_direccion, id_rol FROM usuario ORDER BY id")
                .query((rs, i) -> new Miembro(rs.getLong("id"), rs.getString("nombre"), rs.getString("apellido"),
                        rs.getInt("avatar"), rs.getLong("id_direccion"), rs.getLong("id_rol"),
                        asociaciones.getOrDefault(rs.getLong("id"), List.of()))).list();
        var proyectos = db.sql("SELECT id, nombre, descripcion, inicio, fin, progreso, planeta FROM proyecto ORDER BY id")
                .query(Mision.class).list();
        var direcciones = db.sql("SELECT id, nombre FROM direccion ORDER BY id").query(Opcion.class).list();
        var roles = db.sql("SELECT id, nombre FROM rol ORDER BY id").query(Opcion.class).list();
        return new Panel(usuarios, proyectos, direcciones, roles);
    }

    @Transactional(readOnly = true)
    public Ficha usuario(long id) {
        var proyectos = db.sql("SELECT id_proyecto FROM usuario_proyecto WHERE id_usuario = ? ORDER BY id_proyecto")
                .param(id).query(Long.class).list();
        return db.sql("""
                SELECT id, nombre, apellido, avatar, id_direccion, id_rol, correo, telefono, dni, edad
                FROM usuario WHERE id = ?
                """).param(id).query((rs, i) -> new Ficha(rs.getLong("id"), rs.getString("nombre"),
                        rs.getString("apellido"), rs.getInt("avatar"), rs.getLong("id_direccion"),
                        rs.getLong("id_rol"), proyectos, rs.getString("correo"), rs.getString("telefono"),
                        rs.getString("dni"), rs.getObject("edad", Integer.class)))
                .optional().orElseThrow(EquipoService::ausente);
    }

    private static ResponseStatusException ausente() {
        return new ResponseStatusException(NOT_FOUND, "Registro no encontrado.");
    }

    private long guardar(Long id, String alta, String cambio, Object... valores) {
        if (id == null) {
            var claves = new GeneratedKeyHolder();
            db.sql(alta).params(valores).update(claves, "id");
            return Objects.requireNonNull(claves.getKey()).longValue();
        }
        if (db.sql(cambio).params(valores).param(id).update() == 0) throw ausente();
        return id;
    }

    private static String opcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    public Ficha guardarUsuario(Long id, EquipoController.Usuario datos) {
        if (id != null && db.sql("SELECT id FROM usuario WHERE id = ? FOR UPDATE")
                .param(id).query(Long.class).optional().isEmpty()) throw ausente();
        comprobarReferencias(datos);
        long usuarioId = guardar(id, """
                INSERT INTO usuario (nombre, apellido, avatar, id_direccion, id_rol, correo, telefono, dni, edad)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, """
                UPDATE usuario SET nombre = ?, apellido = ?, avatar = ?, id_direccion = ?, id_rol = ?,
                    correo = ?, telefono = ?, dni = ?, edad = ? WHERE id = ?
                """, datos.nombre().strip(), datos.apellido().strip(), datos.avatar(), datos.direccionId(),
                datos.rolId(), opcional(datos.correo()), opcional(datos.telefono()), opcional(datos.dni()), datos.edad());

        // La ficha y todas sus asignaciones se confirman en la misma transacción.
        if (id != null) db.sql("DELETE FROM usuario_proyecto WHERE id_usuario = ?").param(usuarioId).update();
        if (!datos.proyectos().isEmpty()) {
            var lote = db.sql("INSERT INTO usuario_proyecto (id_usuario, id_proyecto) VALUES (?, ?)").batch();
            for (long proyecto : datos.proyectos()) lote.entry(List.of(usuarioId, proyecto));
            lote.update();
        }
        return usuario(usuarioId);
    }

    private void comprobarReferencias(EquipoController.Usuario datos) {
        var proyectos = datos.proyectos();
        if (new HashSet<>(proyectos).size() != proyectos.size()) {
            throw new ResponseStatusException(BAD_REQUEST, "Hay proyectos repetidos.");
        }
        if (db.sql("SELECT id FROM direccion WHERE id = ? FOR UPDATE")
                .param(datos.direccionId()).query(Long.class).optional().isEmpty()
                || db.sql("SELECT id FROM rol WHERE id = ? FOR UPDATE")
                .param(datos.rolId()).query(Long.class).optional().isEmpty()) {
            throw new ResponseStatusException(BAD_REQUEST, "Comprueba la base y el rol.");
        }
        if (!proyectos.isEmpty()) {
            var ids = db.sql("SELECT id FROM proyecto WHERE id IN (:ids) ORDER BY id FOR UPDATE")
                    .param("ids", proyectos).query(Long.class).list();
            if (ids.size() != proyectos.size()) {
                throw new ResponseStatusException(BAD_REQUEST, "Algún proyecto no existe.");
            }
        }
    }

    public Mision guardarProyecto(Long id, EquipoController.Proyecto datos) {
        LocalDate inicio;
        LocalDate fin;
        try {
            inicio = LocalDate.parse(datos.inicio());
            fin = LocalDate.parse(datos.fin());
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(BAD_REQUEST, "Comprueba las fechas del proyecto.");
        }
        if (fin.isBefore(inicio)) {
            throw new ResponseStatusException(BAD_REQUEST, "La fecha de fin debe ser igual o posterior al inicio.");
        }
        String nombre = datos.nombre().strip();
        String descripcion = datos.descripcion().strip();
        long clave = guardar(id, """
                INSERT INTO proyecto (nombre, descripcion, inicio, fin, progreso, planeta) VALUES (?, ?, ?, ?, ?, ?)
                """, """
                UPDATE proyecto SET nombre = ?, descripcion = ?, inicio = ?, fin = ?, progreso = ?, planeta = ? WHERE id = ?
                """, nombre, descripcion, inicio, fin, datos.progreso(), datos.planeta());
        return new Mision(clave, nombre, descripcion, inicio, fin, datos.progreso(), datos.planeta());
    }

    public Opcion guardarOpcion(String recurso, Long id, String valor) {
        String nombre = valor.strip();
        try {
            long clave = switch (recurso) {
                case "direcciones" -> guardar(id, "INSERT INTO direccion (nombre) VALUES (?)",
                        "UPDATE direccion SET nombre = ? WHERE id = ?", nombre);
                case "roles" -> guardar(id, "INSERT INTO rol (nombre) VALUES (?)",
                        "UPDATE rol SET nombre = ? WHERE id = ?", nombre);
                default -> throw ausente();
            };
            return new Opcion(clave, nombre);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(CONFLICT, "Ese nombre ya está en uso.");
        }
    }

    public void eliminar(String recurso, long id) {
        String sql = switch (recurso) {
            case "direcciones" -> "DELETE FROM direccion WHERE id = ?";
            case "roles" -> "DELETE FROM rol WHERE id = ?";
            case "proyectos" -> "DELETE FROM proyecto WHERE id = ?";
            case "usuarios" -> "DELETE FROM usuario WHERE id = ?";
            default -> throw ausente();
        };
        try {
            if (db.sql(sql).param(id).update() == 0) throw ausente();
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(CONFLICT, "Hay miembros vinculados. Cambia sus asignaciones antes de borrar.");
        }
    }
}
