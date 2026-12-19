package com.exampleSecurity.exampleSecurity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:ignorar_en_demo")
@ActiveProfiles("demo")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class InicioTests {
    @Autowired MockMvc web;

    @Test
    void elAccesoDeMuestraIgnoraLaUrlHeredada(@Autowired javax.sql.DataSource db) throws Exception {
        try (var conexion = db.getConnection()) {
            org.junit.jupiter.api.Assertions.assertTrue(conexion.getMetaData().getURL().startsWith("jdbc:h2:mem:nebula_"));
        }
    }

    @Test
    void inicioConApiOConPanel() throws Exception {
        boolean panel = new ClassPathResource("static/index.html").exists();
        web.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString(panel ? "nebula.js" : "/api/sesion")));
        web.perform(get("/datos.js")).andExpect(status().isOk())
                .andExpect(content().string("globalThis.NEBULA_DEMO = null;"));
        if (panel) {
            for (String ruta : new String[]{"/nebula.js", "/nebula.css", "/arte/nebula.svg",
                    "/arte/tripulante-1.svg", "/arte/marte.jpg"}) {
                web.perform(get(ruta)).andExpect(status().isOk());
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"/users,tripulacion","/usuariopaginada,tripulacion","/users/1/view,usuario-1",
            "/proyectos,misiones","/proyectos/2/view,mision-2","/direccions,bases",
            "/direccions/2/view,bases","/roll,bases","/roll/1/view,bases","/login,acceso"})
    void conservaEnlacesDeLectura(String ruta, String apartado) throws Exception {
        web.perform(get(ruta)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/#" + apartado));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/usuarios/1/delete","/usuario/delete","/proyectos/1/delete","/proyecto/delete",
            "/Direccions/1/delete","/Direccion/delete","/rolls/1/delete","/roll/delete"})
    void unEnlaceAntiguoNoPuedeBorrarDatos(String ruta) throws Exception {
        web.perform(get(ruta).with(user("gestor").roles("ADMIN"))).andExpect(status().isForbidden());
    }
}
