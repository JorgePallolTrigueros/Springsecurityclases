package com.exampleSecurity.exampleSecurity.seguridad;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:privada;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=test",
        "spring.datasource.password=",
        "spring.sql.init.mode=never"
})
@ActiveProfiles("mysql")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class SeguridadMysqlTests extends PruebasSesion {
    private static final String CLAVE = UUID.randomUUID().toString();
    private static final String USUARIO = "operadora";

    @DynamicPropertySource
    static void credenciales(DynamicPropertyRegistry entorno) {
        entorno.add("NEBULA_USER", () -> USUARIO);
        entorno.add("NEBULA_PASSWORD", () -> CLAVE);
    }

    @Test
    void laLecturaEsPrivadaYElAccesoDeMuestraNoExiste() throws Exception {
        web.perform(get("/api/sesion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demo").value(false))
                .andExpect(jsonPath("$.usuario").isEmpty());
        web.perform(get("/api/equipo"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").isNotEmpty());
        web.perform(post("/api/demo").with(csrf())).andExpect(status().isUnauthorized());
        web.perform(post("/api/demo").with(csrf()).with(user("gestor").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloUnaClaveCorrectaConTokenPermiteElAcceso() throws Exception {
        web.perform(post("/api/login").param("username", USUARIO).param("password", CLAVE))
                .andExpect(status().isForbidden());
        web.perform(post("/api/login").with(csrf()).param("username", USUARIO)
                        .param("password", UUID.randomUUID().toString()))
                .andExpect(status().isUnauthorized()).andExpect(unauthenticated())
                .andExpect(jsonPath("$.error").isNotEmpty());
        comprobarSesion(post("/api/login").contentType(APPLICATION_FORM_URLENCODED)
                .param("username", USUARIO).param("password", CLAVE), USUARIO, false);
    }

    @Test
    void gestorEnMemoriaSinCredencialesPredeterminadas(@Autowired UserDetailsService usuarios,
                                                        @Autowired PasswordEncoder codificador) {
        var hash = usuarios.loadUserByUsername(USUARIO).getPassword();
        assertThat(codificador.matches(CLAVE, hash)).isTrue();
        assertThat(codificador.encode(CLAVE).equals(hash)).isFalse();

        var config = new Seguridad();
        var entorno = new MockEnvironment();
        assertThatIllegalStateException().isThrownBy(() -> config.gestor(entorno, codificador));
        entorno.setProperty("NEBULA_USER", USUARIO);
        assertThatIllegalStateException().isThrownBy(() -> config.gestor(entorno, codificador));
        entorno.setProperty("NEBULA_PASSWORD", "a".repeat(13));
        assertThatIllegalStateException().isThrownBy(() -> config.gestor(entorno, codificador));
    }
}
