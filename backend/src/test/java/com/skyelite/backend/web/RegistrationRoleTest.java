package com.skyelite.backend.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The role in the registration body must never decide what the new account may do.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistrationRoleTest {

    @Autowired
    private MockMvc mockMvc;

    private static String body(String email, String role) {
        String roleField = role == null ? "" : ", \"role\": \"" + role + "\"";
        return """
                {"firstName":"Test","lastName":"Pilot","email":"%s","password":"secret123"%s}
                """.formatted(email, roleField);
    }

    @Test
    void registeringAsAdminIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("escalate-admin@skyelite.test", "ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("passenger accounts only")));
    }

    @Test
    void registeringAsOperationsOrAgentIsRejected() throws Exception {
        for (String role : new String[] {"OPERATIONS", "AGENT"}) {
            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body("escalate-" + role.toLowerCase() + "@skyelite.test", role)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void registeringWithoutARoleCreatesAPassenger() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("no-role@skyelite.test", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PASSENGER"));
    }

    @Test
    void aPassengerTokenCannotReachAStaffEndpoint() throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("staff-check@skyelite.test", "PASSENGER")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String token = JsonPath.read(response, "$.token");

        mockMvc.perform(get("/api/v1/bookings").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void aDuplicateEmailIsReportedInPlainWords() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("duplicate-message@skyelite.test", "PASSENGER")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("duplicate-message@skyelite.test", "PASSENGER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("An account with this email already exists."));
    }
}
