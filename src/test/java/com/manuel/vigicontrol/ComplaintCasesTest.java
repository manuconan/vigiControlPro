package com.manuel.vigicontrol;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manuel.vigicontrol.support.IntegrationTest;
import com.manuel.vigicontrol.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Casos de denuncias: solo el ADMIN y quien él autorice pueden verlos.
 */
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ComplaintCasesTest extends IntegrationTest {

    /** Cabecera mínima de un PNG (suficiente para reconocer el tipo) */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String admin;
    private final long seq = System.nanoTime() % 1_000_000_000;

    @BeforeEach
    void login() throws Exception {
        admin = TestUsers.adminToken(mvc, json);
    }

    private JsonNode call(MockHttpServletRequestBuilder request, String token, String body, ResultMatcher expected) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        String content = mvc.perform(request).andExpect(expected).andReturn().getResponse().getContentAsString();
        return content.isEmpty() ? null : json.readTree(content);
    }

    private String caseBody(String number, String document, boolean repeat) {
        return String.format("""
                {"caseNumber":"%s","occurredAt":"%s","facts":"Hurto de herramienta en caja de autocobro",
                 "amount":45.90,"repeatOffender":%s,"suspectName":"Persona de prueba","suspectDocument":"%s"}""",
                number, LocalDateTime.now().minusHours(2).withNano(0), repeat, document);
    }

    @Test
    void sinPermisoNoSeVeNada() throws Exception {
        String guard = TestUsers.guardToken(mvc, json, "nodn" + seq);
        String supervisor = TestUsers.createAndLogin(mvc, json, "nods" + seq, "ROLE_SUPERVISOR").get("token").asText();

        call(get("/complaint-cases"), guard, null, status().isForbidden());
        call(get("/complaint-cases"), supervisor, null, status().isForbidden());
        call(post("/complaint-cases"), supervisor, caseBody("C-NO-" + seq, "00000000T", false), status().isForbidden());
        mvc.perform(get("/complaint-cases")).andExpect(status().isUnauthorized());

        // /auth/me le dice al frontend que no enseñe el menú
        JsonNode me = call(get("/auth/me"), guard, null, status().isOk());
        assertThat(me.get("canAccessComplaints").asBoolean()).isFalse();
    }

    @Test
    void elAdminConcedeYRetiraElPermiso() throws Exception {
        String username = "dn" + seq;
        String guard = TestUsers.guardToken(mvc, json, username);
        long userId = call(get("/users").param("q", username), admin, null, status().isOk()).at("/content/0/id").asLong();

        // Se lo concede: ya puede registrar
        call(put("/users/" + userId), admin, "{\"complaintsAccess\":true}", status().isOk());
        assertThat(call(get("/auth/me"), guard, null, status().isOk()).get("canAccessComplaints").asBoolean()).isTrue();
        long id = call(post("/complaint-cases"), guard, caseBody("C-" + seq, "11.111.111-h", false), status().isCreated())
                .get("id").asLong();

        // Pero borrar es solo del ADMIN
        call(delete("/complaint-cases/" + id), guard, null, status().isForbidden());

        // Se lo retira: deja de tener acceso al momento, con el mismo token
        call(put("/users/" + userId), admin, "{\"complaintsAccess\":false}", status().isOk());
        call(get("/complaint-cases/" + id), guard, null, status().isForbidden());

        call(delete("/complaint-cases/" + id), admin, null, status().isNoContent());
    }

    @Test
    void casoConReincidenciaYFotos() throws Exception {
        String document = String.format("%08d", seq % 100_000_000) + "Z";
        JsonNode first = call(post("/complaint-cases"), admin, caseBody("A-" + seq, document, false), status().isCreated());
        assertThat(first.get("previousCases").asLong()).isZero();
        assertThat(first.get("amount").decimalValue()).isEqualByComparingTo("45.90");

        // El número de caso no se repite
        call(post("/complaint-cases"), admin, caseBody("a-" + seq, document, false), status().isConflict());

        // Segundo caso de la misma persona: se avisa de que hay uno anterior
        JsonNode second = call(post("/complaint-cases"), admin, caseBody("B-" + seq, document, true), status().isCreated());
        assertThat(second.get("previousCases").asLong()).isEqualTo(1);
        long caseId = second.get("id").asLong();

        // Filtro de reincidentes
        JsonNode repeat = call(get("/complaint-cases").param("repeatOffender", "true").param("q", document),
                admin, null, status().isOk());
        assertThat(repeat.get("totalElements").asLong()).isEqualTo(1);

        // Foto: se reconoce por el contenido, no por lo que diga el navegador
        MockMultipartFile png = new MockMultipartFile("file", "cliente.jpg", "image/jpeg", PNG);
        String upload = mvc.perform(multipart("/complaint-cases/" + caseId + "/photos").file(png)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode photo = json.readTree(upload);
        assertThat(photo.get("contentType").asText()).isEqualTo("image/png");

        MockMultipartFile fake = new MockMultipartFile("file", "virus.jpg", "image/jpeg", "esto no es una imagen".getBytes());
        mvc.perform(multipart("/complaint-cases/" + caseId + "/photos").file(fake).header("Authorization", "Bearer " + admin))
                .andExpect(status().isBadRequest());

        // Descargar la foto exige token y no se guarda en caché
        mvc.perform(get("/complaint-cases/" + caseId + "/photos/" + photo.get("id").asLong())
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
        mvc.perform(get("/complaint-cases/" + caseId + "/photos/" + photo.get("id").asLong()))
                .andExpect(status().isUnauthorized());

        JsonNode detail = call(get("/complaint-cases/" + caseId), admin, null, status().isOk());
        assertThat(detail.get("photos").size()).isEqualTo(1);

        // Al borrar el caso se borran sus fotos
        call(delete("/complaint-cases/" + caseId), admin, null, status().isNoContent());
        call(get("/complaint-cases/" + caseId), admin, null, status().isNotFound());
    }

    @Test
    void validaciones() throws Exception {
        call(post("/complaint-cases"), admin, """
                {"caseNumber":"","occurredAt":null,"facts":"","amount":-1}""", status().isBadRequest());
        call(post("/complaint-cases"), admin, String.format("""
                {"caseNumber":"F-%d","occurredAt":"%s","facts":"Futuro","amount":1}""", seq, LocalDateTime.now().plusDays(2).withNano(0)),
                status().isBadRequest());
    }
}
