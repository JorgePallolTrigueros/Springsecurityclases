package com.exampleSecurity.exampleSecurity.equipo;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('ADMIN')")
public class EquipoController {
    private static final String FECHA = "[1-9]\\d{3}-\\d{2}-\\d{2}";
    private final EquipoService equipo;

    public EquipoController(EquipoService equipo) {
        this.equipo = equipo;
    }

    public record Usuario(
            @NotBlank @Size(max = 50) String nombre,
            @NotBlank @Size(max = 50) String apellido,
            @NotNull @Min(1) @Max(8) Integer avatar,
            @NotNull @Positive Long direccionId,
            @NotNull @Positive Long rolId,
            @NotNull @Size(max = 50) List<@NotNull @Positive Long> proyectos,
            @Email @Size(max = 100) String correo,
            @Size(max = 20) String telefono,
            @Size(max = 20) String dni,
            @Min(0) @Max(130) Integer edad) {}

    public record Proyecto(
            @NotBlank @Size(max = 50) String nombre,
            @NotBlank @Size(max = 350) String descripcion,
            @NotNull @Pattern(regexp = FECHA) String inicio,
            @NotNull @Pattern(regexp = FECHA) String fin,
            @NotNull @Min(0) @Max(100) Integer progreso,
            @NotNull @Pattern(regexp = "marte|saturno|neptuno") String planeta) {}

    public record Etiqueta(@NotBlank @Size(max = 60) String nombre) {}

    @GetMapping("/equipo")
    @PreAuthorize("permitAll()")
    public EquipoService.Panel panel() {
        return equipo.panel();
    }

    @GetMapping("/usuarios/{id}")
    public EquipoService.Ficha usuario(@PathVariable @Positive long id) {
        return equipo.usuario(id);
    }

    @PostMapping("/usuarios")
    @ResponseStatus(CREATED)
    public EquipoService.Ficha altaUsuario(@Valid @RequestBody Usuario datos) {
        return equipo.guardarUsuario(null, datos);
    }

    @PutMapping("/usuarios/{id}")
    public EquipoService.Ficha editarUsuario(@PathVariable @Positive long id, @Valid @RequestBody Usuario datos) {
        return equipo.guardarUsuario(id, datos);
    }

    @PostMapping("/proyectos")
    @ResponseStatus(CREATED)
    public EquipoService.Mision altaProyecto(@Valid @RequestBody Proyecto datos) {
        return equipo.guardarProyecto(null, datos);
    }

    @PutMapping("/proyectos/{id}")
    public EquipoService.Mision editarProyecto(@PathVariable @Positive long id, @Valid @RequestBody Proyecto datos) {
        return equipo.guardarProyecto(id, datos);
    }

    @PostMapping("/{recurso:direcciones|roles}")
    @ResponseStatus(CREATED)
    public EquipoService.Opcion altaOpcion(@PathVariable String recurso, @Valid @RequestBody Etiqueta datos) {
        return equipo.guardarOpcion(recurso, null, datos.nombre());
    }

    @PutMapping("/{recurso:direcciones|roles}/{id}")
    public EquipoService.Opcion editarOpcion(@PathVariable String recurso, @PathVariable @Positive long id,
                                            @Valid @RequestBody Etiqueta datos) {
        return equipo.guardarOpcion(recurso, id, datos.nombre());
    }

    @DeleteMapping("/{recurso:usuarios|proyectos|direcciones|roles}/{id}")
    @ResponseStatus(NO_CONTENT)
    public void eliminar(@PathVariable String recurso, @PathVariable @Positive long id) {
        equipo.eliminar(recurso, id);
    }
}
