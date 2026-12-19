package com.exampleSecurity.exampleSecurity.seguridad;

import org.springframework.core.env.Environment;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SesionController {
    record Sesion(boolean demo, String usuario, String csrf) {}

    private final boolean demo;

    SesionController(Environment entorno) {
        demo = !entorno.matchesProfiles("mysql");
    }

    @GetMapping("/api/sesion")
    Sesion estado(Authentication autenticacion, CsrfToken token) {
        return new Sesion(demo, autenticacion == null ? null : autenticacion.getName(), token.getToken());
    }
}
