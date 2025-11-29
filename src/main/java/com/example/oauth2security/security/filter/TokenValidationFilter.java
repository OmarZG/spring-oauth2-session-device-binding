package com.example.oauth2security.security.filter;

import com.example.oauth2security.security.service.TokenBindingService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filter to validate token binding on every request
 * Ensures tokens are used from the same session and device
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TokenValidationFilter extends OncePerRequestFilter {

    private final TokenBindingService tokenBindingService;

    @Value("${security.device.validation.enabled:true}")
    private boolean deviceValidationEnabled;

    @Value("${security.device.validation.strict-mode:true}")
    private boolean strictMode;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        // Skip validation for public endpoints
        String requestURI = request.getRequestURI();
        if (isPublicEndpoint(requestURI)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Check if user is authenticated
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Validate token binding if enabled
        if (deviceValidationEnabled) {
            boolean valid = tokenBindingService.validateTokenBinding(request, strictMode);

            if (!valid) {
                log.warn("Token validation failed for request: {} from IP: {}",
                        requestURI, request.getRemoteAddr());

                // Clear security context
                SecurityContextHolder.clearContext();

                // Invalidate session
                if (request.getSession(false) != null) {
                    request.getSession().invalidate();
                }

                // Return 401 Unauthorized
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"error\":\"Token validation failed\",\"message\":\"Your session has been invalidated due to security concerns\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Check if endpoint is public (doesn't require authentication)
     */
    private boolean isPublicEndpoint(String uri) {
        return uri.startsWith("/login") ||
                uri.startsWith("/oauth2") ||
                uri.startsWith("/public") ||
                uri.startsWith("/error") ||
                uri.equals("/") ||
                uri.startsWith("/css") ||
                uri.startsWith("/js") ||
                uri.startsWith("/images");
    }
}
