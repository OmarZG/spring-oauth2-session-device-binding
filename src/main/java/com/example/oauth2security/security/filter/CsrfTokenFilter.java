package com.example.oauth2security.security.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Custom CSRF protection filter
 * Implements double-submit cookie pattern
 */
@Slf4j
@Component
public class CsrfTokenFilter extends OncePerRequestFilter {

    private static final String CSRF_TOKEN_SESSION_ATTR = "CSRF_TOKEN";
    private static final String CSRF_TOKEN_HEADER = "X-XSRF-TOKEN";
    private static final String CSRF_TOKEN_PARAM = "_csrf";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        String method = request.getMethod();

        // Generate CSRF token for new sessions
        if (session != null && session.getAttribute(CSRF_TOKEN_SESSION_ATTR) == null) {
            String csrfToken = UUID.randomUUID().toString();
            session.setAttribute(CSRF_TOKEN_SESSION_ATTR, csrfToken);
            log.debug("Generated new CSRF token for session: {}", session.getId());
        }

        // Validate CSRF token for state-changing requests
        if (requiresCsrfValidation(method, request.getRequestURI())) {
            if (!validateCsrfToken(request)) {
                log.warn("CSRF validation failed for request: {} from IP: {}",
                        request.getRequestURI(), request.getRemoteAddr());

                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"error\":\"CSRF validation failed\",\"message\":\"Invalid or missing CSRF token\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Check if request requires CSRF validation
     */
    private boolean requiresCsrfValidation(String method, String uri) {
        // Validate POST, PUT, DELETE, PATCH
        if (!method.equals("POST") && !method.equals("PUT") &&
                !method.equals("DELETE") && !method.equals("PATCH")) {
            return false;
        }

        // Skip CSRF for OAuth2 callback (protected by state parameter)
        if (uri.startsWith("/login/oauth2/code/")) {
            return false;
        }

        return true;
    }

    /**
     * Validate CSRF token
     */
    private boolean validateCsrfToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }

        String sessionToken = (String) session.getAttribute(CSRF_TOKEN_SESSION_ATTR);
        if (sessionToken == null) {
            return false;
        }

        // Check header first, then parameter
        String requestToken = request.getHeader(CSRF_TOKEN_HEADER);
        if (requestToken == null) {
            requestToken = request.getParameter(CSRF_TOKEN_PARAM);
        }

        return sessionToken.equals(requestToken);
    }
}
