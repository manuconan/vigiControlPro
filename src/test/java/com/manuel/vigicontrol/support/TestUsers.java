package com.manuel.vigicontrol.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ya no hay registro público: en los tests los usuarios los crea el admin
 * (igual que en la aplicación real) y después inician sesión.
 */
public final class TestUsers {

    public static final String PASSWORD = "Password123";

    private TestUsers() {
    }

    public static String adminToken(MockMvc mvc, ObjectMapper json) throws Exception {
        return login(mvc, json, "admin", "AdminTest123").get("token").asText();
    }

    /** Crea el usuario con el rol indicado (VIGILANTE, SUPERVISOR...) y devuelve la respuesta del login */
    public static JsonNode createAndLogin(MockMvc mvc, ObjectMapper json, String username, String role) throws Exception {
        String admin = adminToken(mvc, json);
        mvc.perform(post("/users")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\",\"roleName\":\"" + role + "\"}"))
                .andExpect(status().isCreated());
        return login(mvc, json, username, PASSWORD);
    }

    /** Atajo: crea un vigilante y devuelve su token */
    public static String guardToken(MockMvc mvc, ObjectMapper json, String username) throws Exception {
        return createAndLogin(mvc, json, username, "ROLE_VIGILANTE").get("token").asText();
    }

    public static JsonNode login(MockMvc mvc, ObjectMapper json, String username, String password) throws Exception {
        MvcResult result = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString());
    }
}
