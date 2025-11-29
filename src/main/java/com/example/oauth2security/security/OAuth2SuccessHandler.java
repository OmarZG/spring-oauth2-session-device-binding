package com.example.oauth2security.security;

import com.example.oauth2security.model.SecureToken;
import com.example.oauth2security.security.service.TokenBindingService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Custom OAuth2 success handler
 * Binds tokens to session and device after successful authentication
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final TokenBindingService tokenBindingService;
    private final OAuth2AuthorizedClientService authorizedClientService;

    @Value("${security.jwt.expiration:3600000}")
    private long tokenExpiration;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication)
            throws IOException, ServletException {

        if (authentication instanceof OAuth2AuthenticationToken oauth2Token) {

            // Get authorized client
            OAuth2AuthorizedClient authorizedClient = authorizedClientService.loadAuthorizedClient(
                    oauth2Token.getAuthorizedClientRegistrationId(),
                    oauth2Token.getName());

            if (authorizedClient != null) {
                OAuth2AccessToken accessToken = authorizedClient.getAccessToken();
                OAuth2RefreshToken refreshToken = authorizedClient.getRefreshToken();

                String userId = oauth2Token.getName();
                String provider = oauth2Token.getAuthorizedClientRegistrationId();

                // Create bound token
                SecureToken secureToken = tokenBindingService.createBoundToken(
                        accessToken.getTokenValue(),
                        refreshToken != null ? refreshToken.getTokenValue() : null,
                        userId,
                        provider,
                        request,
                        tokenExpiration);

                log.info("OAuth2 authentication successful for user: {} via provider: {}",
                        userId, provider);
                log.debug("Created secure token: {}", secureToken.getTokenId());

                // Store user info in session
                request.getSession().setAttribute("USER_ID", userId);
                request.getSession().setAttribute("PROVIDER", provider);
                request.getSession().setAttribute("USER_NAME",
                        oauth2Token.getPrincipal().getAttribute("name"));
                request.getSession().setAttribute("USER_EMAIL",
                        oauth2Token.getPrincipal().getAttribute("email"));
            }
        }

        // Redirect to default success URL
        setDefaultTargetUrl("/dashboard");
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
