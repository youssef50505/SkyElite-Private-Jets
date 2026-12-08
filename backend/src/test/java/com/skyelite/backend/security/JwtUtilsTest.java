package com.skyelite.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;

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
