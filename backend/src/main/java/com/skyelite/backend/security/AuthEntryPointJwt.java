package com.skyelite.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Answers an unauthenticated request with an RFC 7807 problem document.
 * Written by hand on purpose: the response is sent before the request reaches
 * the MVC layer, so no message converter is involved, and the body never echoes
 * the token or the exception message back to the caller.
 */
@Component
@Slf4j
public class AuthEntryPointJwt implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws IOException {
        log.warn("Unauthorized request to {}: {}", request.getRequestURI(), authException.getMessage());

        String instance = request.getRequestURI().replace("\"", "\\\"");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("""
                {"type":"https://api.skyelite.com/errors/unauthorized","title":"Unauthorized","status":401,"detail":"A valid bearer token is required.","instance":"%s"}"""
                .formatted(instance));
    }
}
