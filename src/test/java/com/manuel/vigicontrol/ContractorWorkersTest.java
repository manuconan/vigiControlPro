package com.manuel.vigicontrol;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manuel.vigicontrol.support.IntegrationTest;
import com.manuel.vigicontrol.support.TestUsers;
import com.manuel.vigicontrol.visit.VisitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fichero de trabajadores de contratas y cierre automático de visitas olvidadas.
 */
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ContractorWorkersTest extends IntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private VisitService visitService;

    private String admin;
    private String guard;
    private String supervisor;
    private final long seq = System.nanoTime() % 10_000_000;

    @BeforeEach
    void login() throws Exception {
        admin = TestUsers.adminToken(mvc, json);
        guard = TestUsers.guardToken(mvc, json, "cw" + System.nanoTime() % 1_000_000_000);
        supervisor = TestUsers.createAndLogin(mvc, json, "sup" + System.nanoTime() % 1_000_000_000, "ROLE_SUPERVISOR")
                .get("token").asText();
    }

    private JsonNode call(MockHttpServletRequestBuilder request, String token, String body, ResultMatcher expected) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        String content = mvc.perform(request).andExpect(expected).andReturn().getResponse().getContentAsString();
        return content.isEmpty() ? null : json.readTree(content);
    }

    /** DNI ficticio único en cada test: 8 cifras + letra */
    private String dni(int n) {
        return String.format("%08d", (seq * 10 + n) % 100_000_000) + "T";
    }

    private JsonNode createWorker(String name, String document, String company) throws Exception {
        return call(post("/contractor-workers"), admin,
                String.format("{\"fullName\":\"%s\",\"document\":\"%s\",\"company\":\"%s\"}", name, document, company),
                status().isCreated());
    }

    @Test
    void soloElAdminDaDeAltaTrabajadores() throws Exception {
        String body = "{\"fullName\":\"Prueba\",\"document\":\"" + dni(1) + "\",\"company\":\"Limpiezas Test\"}";
        call(post("/contractor-workers"), guard, body, status().isForbidden());
        call(post("/contractor-workers"), supervisor, body, status().isForbidden());
        call(get("/contractor-workers"), supervisor, null, status().isForbidden());

        // El DNI se guarda normalizado: sin puntos, sin guion y en mayúsculas
        String raw = dni(2);
        String dotted = raw.substring(0, 2) + "." + raw.substring(2, 5) + "." + raw.substring(5, 8) + "-" + raw.substring(8).toLowerCase();
        JsonNode worker = createWorker("Rosa Prueba", dotted, "Limpiezas Test");
        assertThat(worker.get("document").asText()).isEqualTo(raw);
        assertThat(worker.get("active").asBoolean()).isTrue();

        // El mismo DNI no se puede dar de alta dos veces (escrito de otra forma tampoco)
        call(post("/contractor-workers"), admin,
                "{\"fullName\":\"Otra\",\"document\":\"" + raw.toLowerCase() + "\",\"company\":\"X\"}", status().isConflict());
    }

    @Test
    void elEquipoBuscaPorNombreODniYRegistraLaEntrada() throws Exception {
        String document = dni(3);
        JsonNode worker = createWorker("Yolanda Buscable", document, "Limpiezas Test");
        long workerId = worker.get("id").asLong();

        // Búsqueda por nombre y por el principio del DNI escrito con puntos
        JsonNode byName = call(get("/contractor-workers/lookup").param("q", "yolanda busc"), guard, null, status().isOk());
        assertThat(byName.size()).isEqualTo(1);
        String partial = document.substring(0, 2) + "." + document.substring(2, 5);
        JsonNode byDni = call(get("/contractor-workers/lookup").param("q", partial), guard, null, status().isOk());
        assertThat(byDni.findValuesAsText("id")).contains(String.valueOf(workerId));

        // Al elegirlo, los datos de la ficha mandan sobre lo escrito en el formulario
        JsonNode visit = call(post("/visits"), guard, String.format("""
                {"visitorName":"escrito mal","document":"000","visitorType":"CONTRATA",
                 "reason":"Limpieza diaria","workerId":%d}""", workerId), status().isCreated());
        assertThat(visit.get("visitorName").asText()).isEqualTo("Yolanda Buscable");
        assertThat(visit.get("document").asText()).isEqualTo(document);
        assertThat(visit.get("company").asText()).isEqualTo("Limpiezas Test");
        assertThat(visit.get("workerId").asLong()).isEqualTo(workerId);

        // Aparece como "dentro" en el fichero y no puede entrar dos veces
        JsonNode again = call(get("/contractor-workers/lookup").param("q", "yolanda busc"), guard, null, status().isOk());
        assertThat(again.get(0).get("inside").asBoolean()).isTrue();
        call(post("/visits"), guard, String.format("""
                {"visitorName":"x","document":"x","visitorType":"CONTRATA","reason":"Otra vez","workerId":%d}""", workerId),
                status().isConflict());

        // Con entradas registradas no se borra: se desactiva y ya no sale en la búsqueda
        call(delete("/contractor-workers/" + workerId), admin, null, status().isConflict());
        call(put("/contractor-workers/" + workerId), admin, String.format(
                "{\"fullName\":\"Yolanda Buscable\",\"document\":\"%s\",\"company\":\"Limpiezas Test\",\"active\":false}", document),
                status().isOk());
        assertThat(call(get("/contractor-workers/lookup").param("q", "yolanda busc"), guard, null, status().isOk()).size()).isZero();
    }

    @Test
    void unTrabajadorSinEntradasSePuedeBorrar() throws Exception {
        long id = createWorker("Borrable", dni(4), "Limpiezas Test").get("id").asLong();
        call(delete("/contractor-workers/" + id), admin, null, status().isNoContent());
        call(delete("/contractor-workers/" + id), admin, null, status().isNotFound());
    }

    @Test
    void lasVisitasOlvidadasSeCierranAlCambiarDeDia() throws Exception {
        String yesterdayDoc = dni(5);
        String todayDoc = dni(6);
        long old = call(post("/visits"), guard, String.format("""
                {"visitorName":"Se fue sin avisar","document":"%s","visitorType":"CONTRATA","reason":"Limpieza"}""", yesterdayDoc),
                status().isCreated()).get("id").asLong();
        long current = call(post("/visits"), guard, String.format("""
                {"visitorName":"Sigue dentro","document":"%s","visitorType":"CONTRATA","reason":"Limpieza"}""", todayDoc),
                status().isCreated()).get("id").asLong();

        // Simulamos que la primera entró ayer a las 18:00
        LocalDateTime now = LocalDateTime.now();
        jdbc.update("update visits set entered_at = ? where id = ?", now.minusDays(1).withHour(18).withMinute(0), old);

        // Son las 8:00 de hoy (el día de trabajo cambia a las 5:00)
        visitService.closeForgottenVisits(now.withHour(8).withMinute(0), 5);

        JsonNode closed = call(get("/visits").param("q", yesterdayDoc).param("inside", "false"), guard, null, status().isOk());
        assertThat(closed.get("totalElements").asLong()).isEqualTo(1);
        assertThat(closed.at("/content/0/autoClosed").asBoolean()).isTrue();
        assertThat(closed.at("/content/0/exitRegisteredBy").isNull()).isTrue();

        // La de hoy sigue abierta
        JsonNode open = call(get("/visits").param("q", todayDoc).param("inside", "true"), guard, null, status().isOk());
        assertThat(open.at("/content/0/id").asLong()).isEqualTo(current);

        // Filtro "salidas no registradas"
        JsonNode forgotten = call(get("/visits").param("autoClosed", "true").param("inside", "false").param("q", yesterdayDoc),
                guard, null, status().isOk());
        assertThat(forgotten.get("totalElements").asLong()).isEqualTo(1);

        // Repetirlo no cambia nada (idempotente)
        assertThat(visitService.closeForgottenVisits(now.withHour(9), 5)).isZero();
    }

    @Test
    void aLas3DeLaMadrugadaTodaviaNoSeCierraLaContrataDeNoche() throws Exception {
        String doc = dni(7);
        long id = call(post("/visits"), guard, String.format("""
                {"visitorName":"Limpieza nocturna","document":"%s","visitorType":"CONTRATA","reason":"Limpieza"}""", doc),
                status().isCreated()).get("id").asLong();
        LocalDateTime today3am = LocalDateTime.now().withHour(3).withMinute(0);
        jdbc.update("update visits set entered_at = ? where id = ?", today3am.minusHours(5), id); // ayer a las 22:00

        visitService.closeForgottenVisits(today3am, 5);

        JsonNode open = call(get("/visits").param("q", doc).param("inside", "true"), guard, null, status().isOk());
        assertThat(open.get("totalElements").asLong()).isEqualTo(1);
    }
}
