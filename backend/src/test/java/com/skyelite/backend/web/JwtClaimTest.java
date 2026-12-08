package com.skyelite.backend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The role claim in an issued token must name the account's real authorities and nothing else.
 * Spring Security adds its own authentication-factor authority to the Authentication it returns
 * from a password login, and that authority used to be joined into the claim.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JwtClaimTest {

    @Autowired
    private MockMvc mockMvc;

    private String registerAndGetToken(String email) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Claim","lastName":"Check","email":"%s","password":"secret123"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private String loginAndGetToken(String email) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"secret123"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    /** Reads the claim without checking the signature: this is about what the token says. */
    private String roleClaim(String token) {
        String payload = token.split("\\.")[1];
        String json = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
        return JsonPath.read(json, "$.role");
    }

    @Test
    void aPassengerRegistrationIssuesAPassengerOnlyClaim() throws Exception {
        String claim = roleClaim(registerAndGetToken("claim-register@skyelite.test"));
        assertEquals("ROLE_PASSENGER", claim);
        assertFalse(claim.contains("ADMIN"), "claim must not name an admin authority: " + claim);
        assertFalse(claim.contains("FACTOR"), "claim must not carry framework factor authorities: " + claim);
    }

    @Test
    void aPassengerLoginIssuesAPassengerOnlyClaim() throws Exception {
        registerAndGetToken("claim-login@skyelite.test");
        String claim = roleClaim(loginAndGetToken("claim-login@skyelite.test"));
        assertEquals("ROLE_PASSENGER", claim);
        assertFalse(claim.contains("ADMIN"), "claim must not name an admin authority: " + claim);
    }
}
