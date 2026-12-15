package com.manuel.vigicontrol;

import com.manuel.vigicontrol.support.IntegrationTest;
import com.manuel.vigicontrol.support.TestUsers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de extremo a extremo sobre PostgreSQL embebido: seguridad, validación y reglas de negocio.
 */
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ApiIntegrationTest extends IntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ---------- helpers ----------

    private String uniqueName() {
        return "u" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'username':'%s','password':'%s'}", username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String adminToken() throws Exception {
        return login("admin", "AdminTest123");
    }

    /** Vigilante nuevo creado por el admin (ya no existe el registro público) */
    private JsonNode register(String username) throws Exception {
        return TestUsers.createAndLogin(mvc, objectMapper, username, "ROLE_VIGILANTE");
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder builder, String token) {
        return builder.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static String json(String template, Object... args) {
        return String.format(template, args).replace('\'', '"');
    }

    private long createUser(String token, String username, String role) throws Exception {
        MvcResult result = mvc.perform(auth(post("/users"), token)
                        .content(json("{'username':'%s','password':'Password123','roleName':'%s'}", username, role)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    // ---------- autenticación ----------

    @Test
    void adminInicialPuedeHacerLogin() throws Exception {
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'username':'admin','password':'AdminTest123'}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void loginConContrasenaIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'username':'admin','password':'mala'}")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginSinDatosDevuelve400() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elRegistroPublicoNoExiste() throws Exception {
        // Sin token no se puede crear ninguna cuenta: la ruta ya no es pública
        mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'username':'%s','password':'Password123'}", uniqueName())))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'username':'%s','password':'Password123'}", uniqueName())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unVigilanteNoPuedeCrearCuentas() throws Exception {
        String vigilante = register(uniqueName()).get("token").asText();
        mvc.perform(auth(post("/users"), vigilante)
                        .content(json("{'username':'%s','password':'Password123'}", uniqueName())))
                .andExpect(status().isForbidden());
    }

    @Test
    void elAdminCreaVigilantesPorDefecto() throws Exception {
        JsonNode response = register(uniqueName());
        org.junit.jupiter.api.Assertions.assertEquals("ROLE_VIGILANTE", response.get("role").asText());
    }

    @Test
    void meDevuelveUsuarioAutenticado() throws Exception {
        String name = uniqueName();
        String token = register(name).get("token").asText();
        mvc.perform(auth(get("/auth/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(name));
    }

    // ---------- autorización ----------

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalidoDevuelve401() throws Exception {
        mvc.perform(get("/incidents").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void vigilanteEnUsersDevuelve403YNo500() throws Exception {
        String token = register(uniqueName()).get("token").asText();
        mvc.perform(auth(get("/users"), token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    // ---------- usuarios ----------

    @Test
    void adminCreaUsuarioConElRolIndicado() throws Exception {
        mvc.perform(auth(post("/users"), adminToken())
                        .content(json("{'username':'%s','password':'Password123','roleName':'SUPERVISOR'}", uniqueName())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("ROLE_SUPERVISOR"));
    }

    @Test
    void rolInexistenteDevuelve400() throws Exception {
        mvc.perform(auth(post("/users"), adminToken())
                        .content(json("{'username':'%s','password':'Password123','roleName':'JEFE'}", uniqueName())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void usuarioDesactivadoNoPuedeUsarSuToken() throws Exception {
        String name = uniqueName();
        String vigilanteToken = register(name).get("token").asText();
        String admin = adminToken();

        MvcResult users = mvc.perform(auth(get("/users").param("q", name), admin)).andReturn();
        long id = -1;
        for (JsonNode u : objectMapper.readTree(users.getResponse().getContentAsString()).get("content")) {
            if (u.get("username").asText().equals(name)) {
                id = u.get("id").asLong();
            }
        }

        mvc.perform(auth(put("/users/" + id), admin).content("{\"enabled\":false}"))
                .andExpect(status().isOk());

        mvc.perform(auth(get("/incidents"), vigilanteToken))
                .andExpect(status().isUnauthorized());
    }

    // ---------- incidencias ----------

    @Test
    void cicloDeEstadosDeIncidencia() throws Exception {
        String admin = adminToken();

        MvcResult created = mvc.perform(auth(post("/incidents"), admin)
                        .content(json("{'description':'Hurto en cajas','priority':'ALTA','type':'ROBO','zone':'CAJAS'}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABIERTA"))
                .andExpect(jsonPath("$.reportedBy").value("admin"))
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Transición válida
        mvc.perform(auth(patch("/incidents/" + id + "/status"), admin).content("{\"status\":\"CERRADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CERRADA"));

        // Transición no permitida: CERRADA -> RESUELTA
        mvc.perform(auth(patch("/incidents/" + id + "/status"), admin).content("{\"status\":\"RESUELTA\"}"))
                .andExpect(status().isConflict());

        // Estado inexistente
        mvc.perform(auth(patch("/incidents/" + id + "/status"), admin).content("{\"status\":\"INVENTADO\"}"))
                .andExpect(status().isBadRequest());

        // No se pueden añadir intervenciones a una incidencia cerrada
        mvc.perform(auth(post("/interventions"), admin)
                        .content(json("{'description':'Revisión','type':'RONDA','incidentId':%d}", id)))
                .andExpect(status().isConflict());
    }

    @Test
    void vigilantePuedeRegistrarIntervencion() throws Exception {
        String admin = adminToken();
        String vigilante = register(uniqueName()).get("token").asText();

        MvcResult created = mvc.perform(auth(post("/incidents"), admin)
                        .content(json("{'description':'Puerta forzada','priority':'MEDIA','type':'INTRUSION','zone':'ALMACEN'}")))
                .andReturn();
        long incidentId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(auth(post("/interventions"), vigilante)
                        .content(json("{'description':'Revisado el almacén','type':'RONDA','incidentId':%d}", incidentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABIERTA"));

        // La incidencia con intervenciones no se puede borrar
        mvc.perform(auth(delete("/incidents/" + incidentId), admin))
                .andExpect(status().isConflict());
    }

    // ---------- turnos ----------

    @Test
    void turnosValidanFechasYSolapamientos() throws Exception {
        String admin = adminToken();
        String vigilanteName = uniqueName();
        long vigilanteId = createUser(admin, vigilanteName, "VIGILANTE");

        // Fin anterior al inicio -> 400
        mvc.perform(auth(post("/shifts"), admin)
                        .content(json("{'startTime':'2030-01-01T14:00:00','endTime':'2030-01-01T06:00:00',"
                                + "'shiftType':'MAÑANA','zone':'CAJAS','userId':%d}", vigilanteId)))
                .andExpect(status().isBadRequest());

        // Turno correcto, asignado al vigilante
        mvc.perform(auth(post("/shifts"), admin)
                        .content(json("{'startTime':'2030-01-01T06:00:00','endTime':'2030-01-01T14:00:00',"
                                + "'shiftType':'MAÑANA','zone':'CAJAS','userId':%d}", vigilanteId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(vigilanteName))
                .andExpect(jsonPath("$.status").value("PROGRAMADO"));

        // Solapado -> 409
        mvc.perform(auth(post("/shifts"), admin)
                        .content(json("{'startTime':'2030-01-01T10:00:00','endTime':'2030-01-01T18:00:00',"
                                + "'shiftType':'TARDE','zone':'PARKING','userId':%d}", vigilanteId)))
                .andExpect(status().isConflict());

        // El vigilante ve su turno en /shifts/me
        String vigilanteToken = login(vigilanteName, "Password123");
        mvc.perform(auth(get("/shifts/me"), vigilanteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void usuarioConHistoricoNoSeBorra() throws Exception {
        String admin = adminToken();
        String name = uniqueName();
        long id = createUser(admin, name, "VIGILANTE");

        mvc.perform(auth(post("/shifts"), admin)
                        .content(json("{'startTime':'2031-01-01T06:00:00','endTime':'2031-01-01T14:00:00',"
                                + "'shiftType':'MAÑANA','zone':'CAJAS','userId':%d}", id)))
                .andExpect(status().isCreated());

        mvc.perform(auth(delete("/users/" + id), admin))
                .andExpect(status().isConflict());
    }
}
