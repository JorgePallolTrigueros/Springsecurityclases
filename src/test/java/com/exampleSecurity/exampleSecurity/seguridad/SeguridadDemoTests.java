package com.exampleSecurity.exampleSecurity.seguridad;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.test.context.ActiveProfiles;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class SeguridadDemoTests extends PruebasSesion {
    @Test
    void lecturaPublicaYPoliticaDeContenidoLocal() throws Exception {
        web.perform(get("/api/sesion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demo").value(true))
                .andExpect(jsonPath("$.usuario").isEmpty())
                .andExpect(jsonPath("$.csrf").isNotEmpty())
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self'")))
                .andExpect(header().string("Content-Security-Policy", containsString("style-src 'self'")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("Content-Security-Policy", not(containsString("unsafe-inline"))))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
        web.perform(get("/api/equipo")).andExpect(status().isOk());
        web.perform(get("/nebula.sql")).andExpect(status().isUnauthorized());
        web.perform(get("/users/1/borrar").with(user("gestor").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void elAccesoDeMuestraYElCierreRotanLasCredenciales() throws Exception {
        web.perform(post("/api/demo")).andExpect(status().isForbidden());
        web.perform(post("/api/login").with(csrf())).andExpect(status().isUnauthorized());
        comprobarSesion(post("/api/demo"), "gestor", true);
    }

    @Test
    void ningunaEscrituraAceptaAnonimosUsuariosSinPermisoNiSesionesSinToken() throws Exception {
        for (var metodo : List.of(POST, PUT, PATCH, DELETE)) {
            web.perform(request(metodo, "/api/equipo").with(csrf()))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").isNotEmpty());
            web.perform(request(metodo, "/api/equipo").with(csrf()).with(user("lectora").roles("USER")))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").isNotEmpty());
            web.perform(request(metodo, "/api/equipo").with(user("gestor").roles("ADMIN")))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").isNotEmpty());
        }
    }
}
