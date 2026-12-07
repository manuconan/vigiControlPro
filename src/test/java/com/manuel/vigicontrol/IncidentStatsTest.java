package com.manuel.vigicontrol;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manuel.vigicontrol.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /incidents/stats. La base de datos es compartida con otros tests,
 * así que se compara la diferencia antes/después de crear datos.
 */
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class IncidentStatsTest extends IntegrationTest {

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

    private JsonNode stats(String days) throws Exception {
        var request = get("/incidents/stats").header("Authorization", "Bearer " + admin);
        if (days != null) request.param("days", days);
        MvcResult result = mvc.perform(request).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long createIncident(String priority, String zone) throws Exception {
        String body = String.format(
                "{\"description\":\"stats\",\"priority\":\"%s\",\"type\":\"ROBO\",\"zone\":\"%s\"}", priority, zone);
        MvcResult result = mvc.perform(post("/incidents")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long zoneCount(JsonNode stats, String zone) {
        for (JsonNode z : stats.get("byZone")) {
            if (z.get("zone").asText().equals(zone)) return z.get("count").asLong();
        }
        return 0;
    }

    @Test
    void cuentaLasIncidenciasNuevas() throws Exception {
        JsonNode before = stats(null);

        createIncident("CRITICA", "SALA_TECNICA");
        createIncident("BAJA", "SALA_TECNICA");
        long resolved = createIncident("MEDIA", "PARKING");
        mvc.perform(patch("/incidents/" + resolved + "/status")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESUELTA\"}"))
                .andExpect(status().isOk());

        JsonNode after = stats(null);

        assertThat(after.get("total").asLong() - before.get("total").asLong()).isEqualTo(3);
        assertThat(after.get("active").asLong() - before.get("active").asLong()).isEqualTo(2);
        assertThat(after.get("criticalActive").asLong() - before.get("criticalActive").asLong()).isEqualTo(1);
        assertThat(after.get("today").asLong() - before.get("today").asLong()).isEqualTo(3);
        assertThat(after.at("/byStatus/RESUELTA").asLong() - before.at("/byStatus/RESUELTA").asLong()).isEqualTo(1);
        assertThat(after.at("/activeByPriority/BAJA").asLong() - before.at("/activeByPriority/BAJA").asLong()).isEqualTo(1);
        assertThat(zoneCount(after, "SALA_TECNICA") - zoneCount(before, "SALA_TECNICA")).isEqualTo(2);

        // La serie diaria acaba hoy y su último valor coincide con "today"
        JsonNode daily = after.get("daily");
        JsonNode last = daily.get(daily.size() - 1);
        assertThat(last.get("date").asText()).isEqualTo(LocalDate.now().toString());
        assertThat(last.get("count").asLong()).isEqualTo(after.get("today").asLong());
    }

    @Test
    void rellenaLosDiasSinDatosYLimitaLaVentana() throws Exception {
        JsonNode week = stats("7");
        assertThat(week.get("days").asInt()).isEqualTo(7);
        assertThat(week.get("daily").size()).isEqualTo(7);
        assertThat(week.at("/daily/0/date").asText()).isEqualTo(LocalDate.now().minusDays(6).toString());

        // Todos los estados y prioridades aparecen, aunque valgan 0
        assertThat(week.get("byStatus").size()).isEqualTo(4);
        assertThat(week.get("activeByPriority").size()).isEqualTo(4);

        assertThat(stats("1000").get("days").asInt()).isEqualTo(90);
        assertThat(stats("0").get("days").asInt()).isEqualTo(1);
    }

    @Test
    void unVigilantePuedeVerLasEstadisticas() throws Exception {
        String user = "statsuser" + System.nanoTime() % 100000;
        MvcResult result = mvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"Password123\"}"))
                .andReturn();
        String token = objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();

        mvc.perform(get("/incidents/stats").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(14));

        mvc.perform(get("/incidents/stats")).andExpect(status().isUnauthorized());
    }
}
