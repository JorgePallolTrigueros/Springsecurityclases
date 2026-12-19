package com.exampleSecurity.exampleSecurity;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.MediaType;

@Controller
class Inicio {
    @GetMapping("/")
    ResponseEntity<?> inicio() {
        if (new ClassPathResource("static/index.html").exists()) {
            return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(new ClassPathResource("static/index.html"));
        }
        return ResponseEntity.ok("Nébula · API disponible en /api/sesion. Para incluir el panel, consulta el perfil panel del README.");
    }

    // El panel integrado obtiene los datos de la API. El ejemplo estático solo vive en el otro repositorio.
    @GetMapping(value = "/datos.js", produces = "text/javascript")
    ResponseEntity<String> modo() {
        return ResponseEntity.ok("globalThis.NEBULA_DEMO = null;");
    }

    @GetMapping({"/users", "/usuariopaginada"})
    String tripulacion() { return "redirect:/#tripulacion"; }

    @GetMapping("/users/{id}/view")
    String usuario(@PathVariable long id) { return "redirect:/#usuario-" + id; }

    @GetMapping("/proyectos")
    String proyectos() { return "redirect:/#misiones"; }

    @GetMapping("/proyectos/{id}/view")
    String proyecto(@PathVariable long id) { return "redirect:/#mision-" + id; }

    @GetMapping({"/direccions", "/direccions/{id}/view", "/roll", "/roll/{id}/view"})
    String bases() { return "redirect:/#bases"; }

    @GetMapping("/login")
    String sesion() { return "redirect:/#acceso"; }
}
