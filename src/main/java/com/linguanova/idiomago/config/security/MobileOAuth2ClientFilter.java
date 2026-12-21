package com.linguanova.idiomago.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

/**
 * Marks OAuth2 authorization requests initiated from the mobile app (?client=mobile)
 * using a short-lived HttpOnly cookie so OAuth2AuthenticationSuccessHandler can
 * redirect back to the native deep link instead of the web frontend URL.
 */
@Component
public class MobileOAuth2ClientFilter extends OncePerRequestFilter {

    public static final String OAUTH_CLIENT_COOKIE = "IDIOMAGO_OAUTH_CLIENT";
    public static final String MOBILE_CLIENT_VALUE = "mobile";
    private static final String OAUTH2_AUTH_PREFIX = "/oauth2/authorization/";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String path = request.getServletPath();
        if (path != null && path.startsWith(OAUTH2_AUTH_PREFIX)) {
            boolean isMobile = MOBILE_CLIENT_VALUE.equalsIgnoreCase(request.getParameter("client"));
            ResponseCookie cookie = ResponseCookie.from(OAUTH_CLIENT_COOKIE, isMobile ? MOBILE_CLIENT_VALUE : "")
                    .httpOnly(true)
                    .secure(request.isSecure())
                    .sameSite("Lax")
                    .path("/")
                    .maxAge(isMobile ? Duration.ofMinutes(5) : Duration.ZERO)
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        }

        filterChain.doFilter(request, response);
    }
}
