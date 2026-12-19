package com.exampleSecurity.exampleSecurity.seguridad;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

abstract class PruebasSesion {
    @Autowired MockMvc web;
    @Value("${server.servlet.session.cookie.name:JSESSIONID}") String cookie;

    void comprobarSesion(MockHttpServletRequestBuilder acceso, String usuario, boolean demo) throws Exception {
        var sesion = new MockHttpSession();
        String idInicial = sesion.getId();
        String tokenInicial = token(sesion);
        web.perform(acceso.session(sesion).header("X-CSRF-TOKEN", tokenInicial).with(request -> {
                    request.setRequestedSessionId(idInicial);
                    return request;
                }))
                .andExpect(status().isNoContent())
                .andExpect(authenticated().withRoles("ADMIN"));
        assertThat(sesion.getId()).isNotEqualTo(idInicial);

        web.perform(get("/api/sesion").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demo").value(demo))
                .andExpect(jsonPath("$.usuario").value(usuario))
                .andExpect(jsonPath("$.csrf").isNotEmpty());
        web.perform(post("/api/logout").session(sesion).header("X-CSRF-TOKEN", tokenInicial))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").isNotEmpty());
        web.perform(post("/api/logout").session(sesion).header("X-CSRF-TOKEN", token(sesion)))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge(cookie, 0));
        assertThat(sesion.isInvalid()).isTrue();
    }

    private String token(MockHttpSession sesion) throws Exception {
        var respuesta = web.perform(get("/api/sesion").session(sesion))
                .andExpect(status().isOk()).andReturn().getResponse();
        return JsonPath.read(respuesta.getContentAsString(), "$.csrf");
    }
}
