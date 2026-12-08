package com.skyelite.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class JwtUtilsTest {

    @Autowired
    private JwtUtils jwtUtils;

    private Authentication authentication() {
        UserDetailsImpl principal = new UserDetailsImpl(
                UUID.randomUUID(),
                "pilot@skyelite.test",
                "hashed",
                List.of(new SimpleGrantedAuthority("ROLE_PASSENGER")));
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

    @Test
    void aGeneratedTokenCarriesTheUserAndValidates() {
        String token = jwtUtils.generateJwtToken(authentication());
        assertEquals("pilot@skyelite.test", jwtUtils.getUserNameFromJwtToken(token));
        assertTrue(jwtUtils.validateJwtToken(token));
    }

    /** The Authentication Spring Security returns from a password login also carries its own
     *  factor authority; only the account's real authorities belong in the token. */
    @Test
    void theClaimNamesOnlyTheAccountsOwnAuthorities() {
        UserDetailsImpl principal = new UserDetailsImpl(
                UUID.randomUUID(),
                "pilot@skyelite.test",
                "hashed",
                List.of(new SimpleGrantedAuthority("ROLE_PASSENGER")));
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_PASSENGER"), new SimpleGrantedAuthority("FACTOR_PASSWORD")));

        String token = jwtUtils.generateJwtToken(authentication);
        String payload = new String(
                Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);

        assertTrue(payload.contains("\"role\":\"ROLE_PASSENGER\""), payload);
        assertFalse(payload.contains("FACTOR_PASSWORD"), payload);
    }

    @Test
    void aTamperedTokenIsRejected() {
        String token = jwtUtils.generateJwtToken(authentication());
        assertFalse(jwtUtils.validateJwtToken(token + "tampered"));
    }

    @Test
    void anEmptyTokenIsRejected() {
        assertFalse(jwtUtils.validateJwtToken(""));
    }
}
