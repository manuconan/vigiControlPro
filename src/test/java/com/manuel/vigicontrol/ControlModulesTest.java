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
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reglas de negocio de los módulos de control: llaves y EPIs, objetos perdidos,
 * visitas, mantenimiento, relevo, rondas, hurtos, contra incendios y avisos.
 * La base de datos es compartida con otros tests: se usan códigos únicos y diferencias antes/después.
 */
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ControlModulesTest extends IntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String admin;
    private String guard;
    private final String suffix = String.valueOf(System.nanoTime() % 1_000_000);

    @BeforeEach
    void login() throws Exception {
        admin = token(post("/auth/login"), "{\"username\":\"admin\",\"password\":\"AdminTest123\"}");
        guard = token(post("/auth/register"),
                "{\"username\":\"vig" + System.nanoTime() % 1_000_000_000 + "\",\"password\":\"Password123\"}");
    }

    // ------------------------------------------------------------------ helpers

    private String token(MockHttpServletRequestBuilder request, String body) throws Exception {
        MvcResult r = mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private JsonNode call(MockHttpServletRequestBuilder request, String token, Object body, ResultMatcher expected) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String s ? s : json.writeValueAsString(body));
        }
        String content = mvc.perform(request).andExpect(expected).andReturn().getResponse().getContentAsString();
        return content.isEmpty() ? null : json.readTree(content);
    }

    private long createAsset(String code, String category, String nextInspection, String expiry) throws Exception {
        String body = String.format("""
                {"code":"%s","name":"Prueba %s","category":"%s","zone":"ALMACEN",
                 "nextInspection":%s,"expiryDate":%s}""",
                code, code, category,
                nextInspection == null ? "null" : "\"" + nextInspection + "\"",
                expiry == null ? "null" : "\"" + expiry + "\"");
        return call(post("/assets"), admin, body, status().isCreated()).get("id").asLong();
    }

    private JsonNode alerts() throws Exception {
        return call(get("/alerts"), admin, null, status().isOk());
    }

    // ------------------------------------------------------------------ Llaves y EPIs

    @Test
    void entregaYRecogidaDeUnaLlave() throws Exception {
        long keyId = createAsset("LT-" + suffix, "LLAVE", null, null);
        long keysOutBefore = alerts().get("keysOut").asLong();

        // Un vigilante la entrega a una contrata
        JsonNode loan = call(post("/assets/" + keyId + "/loans"), guard, """
                {"holderName":"Juan Pérez","holderCompany":"Limpiezas SA","holderDocument":"12345678Z","reason":"Limpieza muelle"}""",
                status().isCreated());
        assertThat(loan.get("assetCode").asText()).isEqualTo("LT-" + suffix);
        assertThat(loan.get("overdue").asBoolean()).isFalse();

        JsonNode asset = call(get("/assets/" + keyId), guard, null, status().isOk());
        assertThat(asset.get("status").asText()).isEqualTo("PRESTADO");
        assertThat(asset.at("/currentLoan/holderName").asText()).isEqualTo("Juan Pérez");
        assertThat(alerts().get("keysOut").asLong()).isEqualTo(keysOutBefore + 1);

        // No se puede entregar dos veces
        call(post("/assets/" + keyId + "/loans"), guard, "{\"holderName\":\"Otro\"}", status().isConflict());

        // Se recoge en buen estado
        JsonNode returned = call(post("/asset-loans/" + loan.get("id").asLong() + "/return"), guard,
                "{\"condition\":\"CORRECTO\"}", status().isOk());
        assertThat(returned.get("receivedBy").asText()).isNotBlank();
        assertThat(call(get("/assets/" + keyId), guard, null, status().isOk()).get("status").asText()).isEqualTo("DISPONIBLE");

        // No se puede recoger dos veces, y con historial no se puede borrar
        call(post("/asset-loans/" + loan.get("id").asLong() + "/return"), guard, "{\"condition\":\"CORRECTO\"}", status().isConflict());
        call(delete("/assets/" + keyId), admin, null, status().isConflict());

        // El historial aparece filtrando por el objeto
        JsonNode history = call(get("/asset-loans").param("assetId", String.valueOf(keyId)), guard, null, status().isOk());
        assertThat(history.get("totalElements").asLong()).isEqualTo(1);
    }

    @Test
    void unEpiCaducadoORevisionVencidaNoSeEntrega() throws Exception {
        String yesterday = LocalDate.now().minusDays(1).toString();
        String nextYear = LocalDate.now().plusYears(1).toString();
        long attentionBefore = alerts().get("episNotUsable").asLong();

        long expired = createAsset("ARN-C" + suffix, "ARNES", nextYear, yesterday);
        long noReview = createAsset("ARN-R" + suffix, "ARNES", yesterday, nextYear);
        long ok = createAsset("ARN-OK" + suffix, "ARNES", nextYear, nextYear);

        call(post("/assets/" + expired + "/loans"), guard, "{\"holderName\":\"Operario\"}", status().isConflict());
        call(post("/assets/" + noReview + "/loans"), guard, "{\"holderName\":\"Operario\"}", status().isConflict());
        assertThat(call(get("/assets/" + expired), guard, null, status().isOk()).get("available").asBoolean()).isFalse();
        assertThat(alerts().get("episNotUsable").asLong()).isEqualTo(attentionBefore + 2);

        // Uno en buen estado sí; si vuelve dañado queda NO APTO
        JsonNode loan = call(post("/assets/" + ok + "/loans"), guard, "{\"holderName\":\"Operario\"}", status().isCreated());
        call(post("/asset-loans/" + loan.get("id").asLong() + "/return"), guard,
                "{\"condition\":\"DANADO\",\"notes\":\"Costura deshilachada\"}", status().isOk());
        assertThat(call(get("/assets/" + ok), guard, null, status().isOk()).get("status").asText()).isEqualTo("NO_APTO");

        // Filtro "requiere atención" de EPIs
        JsonNode attention = call(get("/assets").param("group", "EPIS").param("attention", "true").param("size", "200"),
                guard, null, status().isOk());
        assertThat(attention.get("content").findValuesAsText("code"))
                .contains("ARN-C" + suffix, "ARN-R" + suffix, "ARN-OK" + suffix);
    }

    @Test
    void elInventarioSoloLoGestionanSupervisores() throws Exception {
        call(post("/assets"), guard, "{\"code\":\"X-" + suffix + "\",\"name\":\"X\",\"category\":\"LLAVE\"}", status().isForbidden());
        createAsset("DUP-" + suffix, "LLAVE", null, null);
        call(post("/assets"), admin, "{\"code\":\"dup-" + suffix + "\",\"name\":\"X\",\"category\":\"LLAVE\"}", status().isConflict());
    }

    // ------------------------------------------------------------------ Objetos perdidos

    @Test
    void objetoPerdidoSoloSeEntregaConNombreYDocumento() throws Exception {
        JsonNode item = call(post("/lost-items"), guard, String.format("""
                {"description":"Cartera marrón","category":"CARTERA_DOCUMENTACION","foundAt":"%s",
                 "foundZone":"CAJAS","foundBy":"Cajera 3","storageLocation":"Caja fuerte"}""",
                LocalDateTime.now().minusDays(40).withNano(0)), status().isCreated());
        long id = item.get("id").asLong();
        assertThat(item.get("status").asText()).isEqualTo("EN_CUSTODIA");
        assertThat(item.get("longInCustody").asBoolean()).isTrue();

        call(post("/lost-items/" + id + "/resolve"), guard, "{\"status\":\"ENTREGADO\",\"ownerName\":\"Ana\"}", status().isBadRequest());
        JsonNode resolved = call(post("/lost-items/" + id + "/resolve"), guard,
                "{\"status\":\"ENTREGADO\",\"ownerName\":\"Ana López\",\"ownerDocument\":\"11111111H\"}", status().isOk());
        assertThat(resolved.get("resolvedBy").asText()).isNotBlank();

        // Cerrado ya no se modifica
        call(post("/lost-items/" + id + "/resolve"), guard, "{\"status\":\"DESECHADO\"}", status().isConflict());
    }

    // ------------------------------------------------------------------ Visitas

    @Test
    void entradaYSalidaDeContrataConTarjeta() throws Exception {
        long insideBefore = alerts().get("visitorsInside").asLong();
        String badge = "T" + suffix;
        String body = String.format("""
                {"visitorName":"Luis Gómez","document":"x1234567l","company":"Ascensores Norte",
                 "visitorType":"CONTRATA","reason":"Revisión montacargas","badge":"%s","vehiclePlate":"1234abc"}""", badge);

        JsonNode visit = call(post("/visits"), guard, body, status().isCreated());
        assertThat(visit.get("document").asText()).isEqualTo("X1234567L");
        assertThat(visit.get("inside").asBoolean()).isTrue();
        assertThat(alerts().get("visitorsInside").asLong()).isEqualTo(insideBefore + 1);

        // La misma tarjeta no se puede dar a otra persona mientras siga dentro
        call(post("/visits"), guard, body.replace("Luis Gómez", "Otro"), status().isConflict());

        call(post("/visits/" + visit.get("id").asLong() + "/exit"), guard, null, status().isOk());
        call(post("/visits/" + visit.get("id").asLong() + "/exit"), guard, null, status().isConflict());

        // Ya fuera, la tarjeta se puede volver a usar
        call(post("/visits"), guard, body.replace("Luis Gómez", "Otro"), status().isCreated());
    }

    // ------------------------------------------------------------------ Mantenimiento

    @Test
    void avisoAMantenimientoConSeguimiento() throws Exception {
        long pendingBefore = alerts().get("maintenancePending").asLong();
        long incidentId = call(post("/incidents"), guard,
                "{\"description\":\"Puerta muelle 2 no cierra\",\"priority\":\"ALTA\",\"type\":\"FALLO_TECNICO\",\"zone\":\"ZONA_CARGA_DESCARGA\"}",
                status().isCreated()).get("id").asLong();

        JsonNode request = call(post("/maintenance-requests"), guard, String.format("""
                {"subject":"Puerta muelle 2 no cierra","recipient":"Mantenimiento Tienda","recipientEmail":"Mantenimiento@Tienda.es",
                 "body":"Se queda abierta 10 cm","zone":"ZONA_CARGA_DESCARGA","incidentId":%d}""", incidentId), status().isCreated());
        long id = request.get("id").asLong();
        assertThat(request.get("status").asText()).isEqualTo("PENDIENTE");
        assertThat(request.get("recipientEmail").asText()).isEqualTo("mantenimiento@tienda.es");
        assertThat(request.get("incidentDescription").asText()).isEqualTo("Puerta muelle 2 no cierra");
        assertThat(alerts().get("maintenancePending").asLong()).isEqualTo(pendingBefore + 1);

        call(patch("/maintenance-requests/" + id + "/status"), guard,
                "{\"status\":\"RESUELTO\",\"notes\":\"Cambiado el muelle\"}", status().isOk());
        assertThat(alerts().get("maintenancePending").asLong()).isEqualTo(pendingBefore);

        // Los destinatarios usados se ofrecen para autocompletar
        JsonNode recipients = call(get("/maintenance-requests/recipients"), guard, null, status().isOk());
        assertThat(recipients.findValuesAsText("name")).contains("Mantenimiento Tienda");

        // Correo mal escrito
        call(post("/maintenance-requests"), guard,
                "{\"subject\":\"x\",\"recipient\":\"y\",\"recipientEmail\":\"no-es-correo\"}", status().isBadRequest());
    }

    // ------------------------------------------------------------------ Libro de relevo

    @Test
    void lasNovedadesDelRelevoSeMarcanComoLeidas() throws Exception {
        long unreadBefore = call(get("/alerts"), guard, null, status().isOk()).get("handoverUnread").asLong();

        JsonNode note = call(post("/handover-notes"), admin,
                "{\"content\":\"La puerta del muelle 3 queda sin alarma esta noche\",\"important\":true}", status().isCreated());
        assertThat(note.get("mine").asBoolean()).isTrue();
        assertThat(note.get("readByMe").asBoolean()).isTrue();

        JsonNode guardAlerts = call(get("/alerts"), guard, null, status().isOk());
        assertThat(guardAlerts.get("handoverUnread").asLong()).isEqualTo(unreadBefore + 1);
        assertThat(guardAlerts.get("handoverUnreadImportant").asLong()).isPositive();

        JsonNode unread = call(get("/handover-notes").param("unread", "true"), guard, null, status().isOk());
        assertThat(unread.get("content").findValuesAsText("id")).contains(note.get("id").asText());

        call(post("/handover-notes/" + note.get("id").asLong() + "/read"), guard, null, status().isNoContent());
        call(post("/handover-notes/read-all"), guard, null, status().isOk());
        assertThat(call(get("/alerts"), guard, null, status().isOk()).get("handoverUnread").asLong()).isZero();

        JsonNode list = call(get("/handover-notes"), admin, null, status().isOk());
        JsonNode mine = list.get("content").get(0);
        assertThat(mine.get("readers")).isNotEmpty();

        // Un vigilante no puede borrar lo que escribió otro
        call(delete("/handover-notes/" + note.get("id").asLong()), guard, null, status().isForbidden());
    }

    // ------------------------------------------------------------------ Rondas

    @Test
    void rondaCompletaEIncompleta() throws Exception {
        // Se dejan solo dos puntos activos (otros tests no usan rondas)
        for (JsonNode p : call(get("/patrol-points"), admin, null, status().isOk())) {
            JsonNode body = json.createObjectNode()
                    .put("name", p.get("name").asText()).put("zone", p.get("zone").asText())
                    .put("position", p.get("position").asInt()).put("active", false);
            call(put("/patrol-points/" + p.get("id").asLong()), admin, body, status().isOk());
        }
        long p1 = call(post("/patrol-points"), admin, "{\"name\":\"Muelle\",\"zone\":\"ZONA_CARGA_DESCARGA\",\"position\":1,\"active\":true}",
                status().isCreated()).get("id").asLong();
        long p2 = call(post("/patrol-points"), admin, "{\"name\":\"Salida 4\",\"zone\":\"SALIDA_EMERGENCIA\",\"position\":2,\"active\":true}",
                status().isCreated()).get("id").asLong();

        JsonNode patrol = call(post("/patrols"), guard, null, status().isCreated());
        long id = patrol.get("id").asLong();
        assertThat(patrol.get("points")).hasSize(2);
        call(post("/patrols"), guard, null, status().isConflict());
        call(get("/patrols/current"), guard, null, status().isOk());

        call(post("/patrols/" + id + "/checks"), guard, "{\"pointId\":" + p1 + ",\"ok\":true}", status().isOk());
        JsonNode afterAnomaly = call(post("/patrols/" + id + "/checks"), guard,
                "{\"pointId\":" + p2 + ",\"ok\":false,\"notes\":\"Palé bloqueando la salida\"}", status().isOk());
        assertThat(afterAnomaly.get("anomalies").asLong()).isEqualTo(1);

        JsonNode finished = call(post("/patrols/" + id + "/finish"), guard, null, status().isOk());
        assertThat(finished.get("status").asText()).isEqualTo("COMPLETADA");
        call(get("/patrols/current"), guard, null, status().isNoContent());

        // Otra ronda terminada sin revisar todo -> INCOMPLETA
        long second = call(post("/patrols"), guard, null, status().isCreated()).get("id").asLong();
        call(post("/patrols/" + second + "/checks"), guard, "{\"pointId\":" + p1 + ",\"ok\":true}", status().isOk());
        assertThat(call(post("/patrols/" + second + "/finish"), guard, "{\"notes\":\"Aviso de incendio, interrumpida\"}",
                status().isOk()).get("status").asText()).isEqualTo("INCOMPLETA");

        // Un punto ya revisado no se borra: se desactiva
        call(delete("/patrol-points/" + p1), admin, null, status().isConflict());

        JsonNode withAnomalies = call(get("/patrols").param("withAnomalies", "true"), admin, null, status().isOk());
        assertThat(withAnomalies.get("content").findValuesAsText("id")).contains(String.valueOf(id));
    }

    // ------------------------------------------------------------------ Hurtos

    @Test
    void hurtosYSusTotales() throws Exception {
        JsonNode before = call(get("/thefts/stats").param("days", "7"), guard, null, status().isOk());
        call(post("/thefts"), guard, String.format("""
                {"occurredAt":"%s","zone":"PASILLO_VENTA","products":"2 taladros","recoveredValue":189.98,
                 "lostValue":0,"detained":true,"policeNotified":true,"complaintNumber":"D-%s"}""",
                LocalDateTime.now().minusHours(1).withNano(0), suffix), status().isCreated());

        JsonNode after = call(get("/thefts/stats").param("days", "7"), guard, null, status().isOk());
        assertThat(after.get("count").asLong() - before.get("count").asLong()).isEqualTo(1);
        assertThat(after.get("detained").asLong() - before.get("detained").asLong()).isEqualTo(1);
        assertThat(after.get("recoveredValue").decimalValue().subtract(before.get("recoveredValue").decimalValue()))
                .isEqualByComparingTo("189.98");

        call(post("/thefts"), guard, "{\"occurredAt\":\"2020-01-01T10:00:00\",\"zone\":\"CAJAS\",\"products\":\"x\","
                + "\"recoveredValue\":-1,\"lostValue\":0}", status().isBadRequest());
    }

    @Test
    void analisisPorSeccionSitioYPerfil() throws Exception {
        JsonNode before = call(get("/thefts/analysis").param("days", "30"), guard, null, status().isOk());
        String now = LocalDateTime.now().minusMinutes(5).withNano(0).toString();

        // Hurto de herramientas con perfil
        call(post("/thefts"), guard, String.format("""
                {"occurredAt":"%s","zone":"PASILLO_VENTA","products":"Taladro","recoveredValue":99.90,"lostValue":0,
                 "section":"HERRAMIENTAS","suspectSex":"HOMBRE","suspectAge":"DE_26_A_35","suspectsCount":2,
                 "method":"ARRANCA_BLISTER","repeatOffender":true}""", now), status().isCreated());
        // Dos blísteres de herramientas en el mismo sitio (escrito distinto) y uno de electricidad
        for (String place : new String[]{"Pasillo 12, detrás de pinturas", "  pasillo 12,   DETRÁS de pinturas "}) {
            call(post("/packaging-finds"), guard, String.format("""
                    {"foundAt":"%s","zone":"PASILLO_VENTA","location":"%s","section":"HERRAMIENTAS",
                     "product":"Brocas %s","quantity":3,"estimatedValue":15}""", now, place, suffix), status().isCreated());
        }
        // El producto es opcional: a menudo solo aparece el blíster vacío
        call(post("/packaging-finds"), guard, String.format("""
                {"foundAt":"%s","zone":"JARDINERIA_EXTERIOR","location":"Junto a macetas","section":"ELECTRICIDAD",
                 "quantity":1}""", now), status().isCreated());

        JsonNode after = call(get("/thefts/analysis").param("days", "30"), guard, null, status().isOk());
        assertThat(after.get("thefts").asLong() - before.get("thefts").asLong()).isEqualTo(1);
        assertThat(after.get("finds").asLong() - before.get("finds").asLong()).isEqualTo(3);
        assertThat(after.get("repeatOffenders").asLong() - before.get("repeatOffenders").asLong()).isEqualTo(1);
        assertThat(after.get("byHour")).hasSize(24);
        assertThat(after.get("byWeekday")).hasSize(7);

        JsonNode tools = section(after, "HERRAMIENTAS");
        long toolsFindsBefore = section(before, "HERRAMIENTAS") == null ? 0 : section(before, "HERRAMIENTAS").get("finds").asLong();
        assertThat(tools.get("finds").asLong() - toolsFindsBefore).isEqualTo(2);

        // Los dos textos del mismo sitio se agrupan en uno
        JsonNode place = null;
        for (JsonNode l : after.get("topFindLocations")) {
            if (l.get("location").asText().toLowerCase().contains("pasillo 12")) place = l;
        }
        assertThat(place).isNotNull();
        assertThat(place.get("finds").asLong()).isGreaterThanOrEqualTo(2);
        assertThat(place.get("items").asLong()).isGreaterThanOrEqualTo(6);

        // El perfil admite solo valores del catálogo
        call(post("/thefts"), guard, String.format("""
                {"occurredAt":"%s","zone":"CAJAS","products":"x","recoveredValue":0,"lostValue":0,
                 "suspectSex":"OTRO_VALOR"}""", now), status().isBadRequest());
        // Un blíster sin sitio no se registra
        call(post("/packaging-finds"), guard, String.format("""
                {"foundAt":"%s","zone":"CAJAS","location":" ","section":"PINTURA","product":"x","quantity":1}""", now),
                status().isBadRequest());
        // Borrar es solo de supervisores
        long findId = call(get("/packaging-finds").param("q", suffix), guard, null, status().isOk())
                .get("content").get(0).get("id").asLong();
        call(delete("/packaging-finds/" + findId), guard, null, status().isForbidden());
        call(delete("/packaging-finds/" + findId), admin, null, status().isNoContent());
    }

    private static JsonNode section(JsonNode analysis, String name) {
        for (JsonNode s : analysis.get("bySection")) {
            if (s.get("section").asText().equals(name)) return s;
        }
        return null;
    }

    // ------------------------------------------------------------------ Contra incendios

    @Test
    void comprobacionesDeExtintores() throws Exception {
        long deficienciesBefore = alerts().get("fireDeficiencies").asLong();
        long id = call(post("/fire-equipment"), admin, String.format("""
                {"code":"EXT-%s","type":"EXTINTOR","location":"Pasillo 12","zone":"PASILLO_VENTA",
                 "nextReview":"%s","active":true}""", suffix, LocalDate.now().plusMonths(6)), status().isCreated()).get("id").asLong();

        JsonNode fresh = call(get("/fire-equipment/" + id), guard, null, status().isOk());
        assertThat(fresh.get("checkOverdue").asBoolean()).isTrue();

        call(post("/fire-equipment/" + id + "/checks"), guard, "{\"result\":\"DEFICIENCIA\",\"notes\":\"Sin precinto\"}", status().isCreated());
        JsonNode deficient = call(get("/fire-equipment/" + id), guard, null, status().isOk());
        assertThat(deficient.get("deficiency").asBoolean()).isTrue();
        assertThat(deficient.get("checkOverdue").asBoolean()).isFalse();
        assertThat(alerts().get("fireDeficiencies").asLong()).isEqualTo(deficienciesBefore + 1);

        JsonNode attention = call(get("/fire-equipment").param("attention", "true").param("size", "200"), guard, null, status().isOk());
        assertThat(attention.get("content").findValuesAsText("code")).contains("EXT-" + suffix);

        call(post("/fire-equipment/" + id + "/checks"), guard, "{\"result\":\"OK\"}", status().isCreated());
        assertThat(call(get("/fire-equipment/" + id), guard, null, status().isOk()).get("deficiency").asBoolean()).isFalse();
        assertThat(call(get("/fire-equipment/" + id + "/checks"), guard, null, status().isOk()).get("totalElements").asLong()).isEqualTo(2);

        // Solo supervisores dan de alta equipos
        call(post("/fire-equipment"), guard, "{\"code\":\"E\",\"type\":\"BIE\",\"location\":\"x\",\"zone\":\"CAJAS\",\"active\":true}",
                status().isForbidden());
    }

    @Test
    void losAvisosNecesitanSesion() throws Exception {
        mvc.perform(get("/alerts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/alerts").header("Authorization", "Bearer " + guard))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keysOut").isNumber());
    }
}
