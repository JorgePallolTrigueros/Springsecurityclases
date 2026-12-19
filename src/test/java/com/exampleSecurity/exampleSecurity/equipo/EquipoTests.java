package com.exampleSecurity.exampleSecurity.equipo;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@Transactional
class EquipoTests {
    private static final String USUARIO = """
            {"nombre":"Iria","apellido":"Soto","avatar":8,"direccionId":1,"rolId":1,
             "proyectos":[1,2],"correo":"iria@example.org","telefono":"000000000","dni":"FICTICIO","edad":32}
            """;
    private static final String PROYECTO = """
            {"nombre":"Noche polar","descripcion":"Ensayo de antenas","inicio":"2031-02-01",
             "fin":"2031-03-01","progreso":0,"planeta":"marte"}
            """;
    @Autowired MockMvc api;

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder peticion, String datos) {
        return peticion.with(csrf()).contentType(APPLICATION_JSON).content(datos);
    }

    private long crear(String recurso, String datos) throws Exception {
        var respuesta = api.perform(json(post("/api/" + recurso), datos))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber()).andReturn();
        return ((Number) JsonPath.read(respuesta.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    void elPanelPublicoNoContieneCamposPrivados() throws Exception {
        long id = crear("usuarios", USUARIO);
        var respuesta = api.perform(get("/api/equipo").with(anonymous()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.proyectos").isArray())
                .andExpect(jsonPath("$.direcciones").isArray()).andExpect(jsonPath("$.roles").isArray()).andReturn();
        List<Map<String, Object>> usuarios = JsonPath.read(respuesta.getResponse().getContentAsString(), "$.usuarios");
        assertThat(usuarios).anyMatch(u -> ((Number) u.get("id")).longValue() == id);
        var campos = Set.of("id", "nombre", "apellido", "avatar", "direccionId", "rolId", "proyectos");
        for (var ficha : usuarios) assertThat(ficha.keySet()).isEqualTo(campos);
        api.perform(get("/api/usuarios/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("iria@example.org"))
                .andExpect(jsonPath("$.telefono").value("000000000"))
                .andExpect(jsonPath("$.dni").value("FICTICIO"))
                .andExpect(jsonPath("$.edad").value(32));
    }

    @Test
    void laFichaPrivadaYLaEdicionRequierenAdministrador() throws Exception {
        api.perform(get("/api/usuarios/1").with(anonymous())).andExpect(status().isUnauthorized());
        api.perform(get("/api/usuarios/1").with(user("lector"))).andExpect(status().isForbidden());
        api.perform(json(post("/api/proyectos"), PROYECTO).with(user("lector")))
                .andExpect(status().isForbidden());
        api.perform(delete("/api/usuarios/1")).andExpect(status().isForbidden());
    }

    @Test
    void editarMiembroSustituyeAsignacionesYPermiteDejarLaListaVacia() throws Exception {
        long id = crear("usuarios", USUARIO);
        String ruta = "/api/usuarios/" + id;
        String cambio = """
                {"nombre":"Ana","apellido":"D'Arco","avatar":1,"direccionId":2,"rolId":3,"proyectos":[2,3]}
                """;
        api.perform(json(put(ruta), cambio)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id)).andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.proyectos").value(contains(2, 3)))
                .andExpect(jsonPath("$.correo").doesNotExist());
        api.perform(json(put(ruta), cambio.replace("[2,3]", "[]"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.proyectos").isEmpty());
        api.perform(delete(ruta).with(csrf())).andExpect(status().isNoContent());
        api.perform(get(ruta)).andExpect(status().isNotFound());
    }

    @Test
    void lasReferenciasInvalidasNoCambianLaFichaNiSusAsignaciones() throws Exception {
        String ruta = "/api/usuarios/" + crear("usuarios", USUARIO);
        String cambios = USUARIO.replace("Iria", "Otra");
        for (String datos : List.of(cambios.replace("[1,2]", "[3,3]"),
                cambios.replace("[1,2]", "[1,999999]"), cambios.replace("[1,2]", "[null]"),
                cambios.replace("direccionId\":1", "direccionId\":999999"),
                cambios.replace("rolId\":1", "rolId\":999999"))) {
            api.perform(json(put(ruta), datos)).andExpect(status().isBadRequest());
        }
        api.perform(get(ruta)).andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Iria"))
                .andExpect(jsonPath("$.proyectos").value(contains(1, 2)));
    }

    @Test
    void seValidanLongitudesTiposYLimitesDeUsuario() throws Exception {
        for (String datos : List.of(USUARIO.replace("Iria", " "), USUARIO.replace("Soto", "s".repeat(51)),
                USUARIO.replace("avatar\":8", "avatar\":9"), USUARIO.replace("edad\":32", "edad\":131"),
                USUARIO.replace("000000000", "1".repeat(21)), USUARIO.replace("FICTICIO", "A".repeat(21)),
                USUARIO.replace("iria@example.org", "correo incorrecto"), USUARIO.replace("[1,2]", "[0]"))) {
            api.perform(json(post("/api/usuarios"), datos)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void lasFechasDebenExistirYElProgresoYElPlanetaDebenSerValidos() throws Exception {
        for (String datos : List.of(PROYECTO.replace("2031-03-01", "2031-01-31"),
                PROYECTO.replace("2031-03-01", "2031-02-29"), PROYECTO.replace("marte", "venus"),
                PROYECTO.replace("progreso\":0", "progreso\":101"), PROYECTO.replace("progreso\":0", "progreso\":0.5"),
                PROYECTO.replace("Ensayo de antenas", "a".repeat(351)))) {
            api.perform(json(post("/api/proyectos"), datos)).andExpect(status().isBadRequest());
        }
        long id = crear("proyectos", PROYECTO);
        String cambio = PROYECTO.replace("2031-03-01", "2031-02-01").replace("progreso\":0", "progreso\":100");
        api.perform(json(put("/api/proyectos/" + id), cambio)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fin").value("2031-02-01")).andExpect(jsonPath("$.progreso").value(100));
    }

    @Test
    void noSeEliminanLosRecursosEnUso() throws Exception {
        long base = crear("direcciones", "{\"nombre\":\"Base de ensayo\"}");
        long rol = crear("roles", "{\"nombre\":\"Piloto de ensayo\"}");
        long proyecto = crear("proyectos", PROYECTO);
        long persona = crear("usuarios", USUARIO.replace("direccionId\":1", "direccionId\":" + base)
                .replace("rolId\":1", "rolId\":" + rol).replace("[1,2]", "[" + proyecto + "]"));
        var rutas = List.of("/api/roles/" + rol, "/api/direcciones/" + base, "/api/proyectos/" + proyecto);
        for (String ruta : rutas) api.perform(delete(ruta).with(csrf())).andExpect(status().isConflict());
        api.perform(delete("/api/usuarios/" + persona).with(csrf())).andExpect(status().isNoContent());
        for (String ruta : rutas) api.perform(delete(ruta).with(csrf())).andExpect(status().isNoContent());
    }

    @Test
    void lasBasesYLosRolesSePuedenRenombrarSinDuplicados() throws Exception {
        for (String recurso : List.of("direcciones", "roles")) {
            long id = crear(recurso, "{\"nombre\":\"Luna de prueba\"}");
            String datos = "{\"nombre\":\"Sol de prueba\"}";
            api.perform(json(put("/api/" + recurso + "/" + id), datos)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.nombre").value("Sol de prueba"));
            api.perform(json(post("/api/" + recurso), datos)).andExpect(status().isConflict());
            api.perform(json(post("/api/" + recurso), "{\"nombre\":\"" + "a".repeat(61) + "\"}"))
                    .andExpect(status().isBadRequest());
        }
    }
}
