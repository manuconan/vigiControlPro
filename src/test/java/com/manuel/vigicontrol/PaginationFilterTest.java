package com.manuel.vigicontrol;

import com.manuel.vigicontrol.support.IntegrationTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Paginación, filtros y ordenación de los listados.
 * Cada test crea sus datos con un texto único y filtra por él (q=...),
 * así no depende de lo que hayan creado otros tests.
 */
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class PaginationFilterTest extends IntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String admin;

    @BeforeEach
    void loginAdmin() throws Exception {
        MvcResult result = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"AdminTest123\"}"))
                .andReturn();
        admin = objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON);
    }

    private long createIncident(String description, String priority, String zone) throws Exception {
        String body = String.format(
                "{\"description\":\"%s\",\"priority\":\"%s\",\"type\":\"ROBO\",\"zone\":\"%s\"}",
                description, priority, zone);
        MvcResult result = mvc.perform(auth(post("/incidents")).content(body)).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String tag() {
        return "tag" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void paginaYDevuelveMetadatos() throws Exception {
        String tag = tag();
        for (int i = 0; i < 5; i++) {
            createIncident(tag + " numero " + i, "MEDIA", "CAJAS");
        }

        mvc.perform(auth(get("/incidents")).param("q", tag).param("size", "2").param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Última página: solo queda 1
        mvc.perform(auth(get("/incidents")).param("q", tag).param("size", "2").param("page", "2"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void filtraPorVariosCamposALaVez() throws Exception {
        String tag = tag();
        createIncident(tag + " a", "CRITICA", "PARKING");
        createIncident(tag + " b", "CRITICA", "CAJAS");
        createIncident(tag + " c", "BAJA", "PARKING");

        mvc.perform(auth(get("/incidents"))
                        .param("q", tag)
                        .param("priority", "CRITICA")
                        .param("zone", "PARKING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].description").value(tag + " a"));

        // Varios valores para el mismo filtro (OR dentro del campo)
        mvc.perform(auth(get("/incidents"))
                        .param("q", tag)
                        .param("priority", "CRITICA", "BAJA"))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void filtraPorEstadoYFechas() throws Exception {
        String tag = tag();
        long id = createIncident(tag + " cerrada", "ALTA", "ALMACEN");
        createIncident(tag + " abierta", "ALTA", "ALMACEN");
        mvc.perform(auth(patch("/incidents/" + id + "/status")).content("{\"status\":\"CERRADA\"}"));

        mvc.perform(auth(get("/incidents")).param("q", tag).param("status", "ABIERTA"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[*].status", everyItem(is("ABIERTA"))));

        String today = LocalDate.now().toString();
        String tomorrow = LocalDate.now().plusDays(1).toString();

        mvc.perform(auth(get("/incidents")).param("q", tag).param("from", today).param("to", today))
                .andExpect(jsonPath("$.totalElements").value(2));

        mvc.perform(auth(get("/incidents")).param("q", tag).param("from", tomorrow))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void ordenaPorCampoPermitido() throws Exception {
        String tag = tag();
        createIncident(tag + " primera", "MEDIA", "CAJAS");
        createIncident(tag + " segunda", "MEDIA", "CAJAS");

        mvc.perform(auth(get("/incidents")).param("q", tag).param("sort", "id,asc"))
                .andExpect(jsonPath("$.content[0].description").value(tag + " primera"));

        mvc.perform(auth(get("/incidents")).param("q", tag).param("sort", "id,desc"))
                .andExpect(jsonPath("$.content[0].description").value(tag + " segunda"));
    }

    @Test
    void busquedaDeTextoEscapaComodines() throws Exception {
        String tag = tag();
        createIncident(tag + " normal", "MEDIA", "CAJAS");

        // "%" no debe actuar como comodín y devolverlo todo
        mvc.perform(auth(get("/incidents")).param("q", tag + "%"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void parametrosInvalidosDevuelven400() throws Exception {
        mvc.perform(auth(get("/incidents")).param("sort", "password,asc"))
                .andExpect(status().isBadRequest());

        mvc.perform(auth(get("/incidents")).param("status", "INVENTADO"))
                .andExpect(status().isBadRequest());

        mvc.perform(auth(get("/incidents")).param("from", "no-es-fecha"))
                .andExpect(status().isBadRequest());

        mvc.perform(auth(get("/incidents")).param("from", "2026-12-31").param("to", "2026-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tamanoDePaginaLimitadoA100() throws Exception {
        mvc.perform(auth(get("/incidents")).param("size", "5000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void filtraUsuariosPorRolAceptandoNombreCorto() throws Exception {
        String name = tag();
        mvc.perform(auth(post("/users")).content(String.format(
                "{\"username\":\"%s\",\"password\":\"Password123\",\"roleName\":\"SUPERVISOR\"}", name)));

        mvc.perform(auth(get("/users")).param("q", name).param("role", "SUPERVISOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(auth(get("/users")).param("q", name).param("role", "ROLE_VIGILANTE"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void supervisorPuedeVerUsuariosAsignablesPeroNoElListadoCompleto() throws Exception {
        String name = tag();
        mvc.perform(auth(post("/users")).content(String.format(
                "{\"username\":\"%s\",\"password\":\"Password123\",\"roleName\":\"SUPERVISOR\"}", name)));
        MvcResult login = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"username\":\"%s\",\"password\":\"Password123\"}", name)))
                .andReturn();
        String supervisor = objectMapper.readTree(login.getResponse().getContentAsString()).get("token").asText();

        mvc.perform(get("/users/assignable").header("Authorization", "Bearer " + supervisor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].role", everyItem(org.hamcrest.Matchers.not("ROLE_ADMIN"))));

        mvc.perform(get("/users").header("Authorization", "Bearer " + supervisor))
                .andExpect(status().isForbidden());
    }

    @Test
    void filtraIntervencionesPorIncidencia() throws Exception {
        String tag = tag();
        long incidentA = createIncident(tag + " A", "MEDIA", "CAJAS");
        long incidentB = createIncident(tag + " B", "MEDIA", "CAJAS");

        for (long incident : new long[]{incidentA, incidentA, incidentB}) {
            mvc.perform(auth(post("/interventions")).content(String.format(
                    "{\"description\":\"Ronda %s\",\"type\":\"RONDA\",\"incidentId\":%d}", tag, incident)));
        }

        mvc.perform(auth(get("/interventions")).param("incidentId", String.valueOf(incidentA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mvc.perform(auth(get("/interventions")).param("q", tag).param("status", "ABIERTA"))
                .andExpect(jsonPath("$.totalElements").value(3));
    }
}
