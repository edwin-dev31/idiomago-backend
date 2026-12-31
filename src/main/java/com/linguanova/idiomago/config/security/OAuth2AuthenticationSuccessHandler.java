package com.linguanova.idiomago.config.security;

import com.linguanova.idiomago.config.jwt.JwtUtil;
import com.linguanova.idiomago.presentation.dto.user.CreateUserDTO;
import com.linguanova.idiomago.service.impl.auth.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.UUID;

@Component
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtUtil jwtUtil;
    private final UserService userService;
    private final String frontendBaseUrl;
    private final String mobileOAuthRedirectUri;

    public OAuth2AuthenticationSuccessHandler(
            JwtUtil jwtUtil,
            @Lazy UserService userService,
            @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl,
            @Value("${app.mobile.oauth-redirect-uri:idiomago://oauth2-success}") String mobileOAuthRedirectUri) {
        this.jwtUtil = jwtUtil;
        this.userService = userService;
        this.frontendBaseUrl = frontendBaseUrl;
        this.mobileOAuthRedirectUri = mobileOAuthRedirectUri;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        DefaultOAuth2User oAuth2User = (DefaultOAuth2User) authentication.getPrincipal();
        String registrationId = ((org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken) authentication).getAuthorizedClientRegistrationId();

        String email = null;
        String username = null;
        final String EMAIL_ATTRIBUTE = "email";

        switch (registrationId) {
            case "github":
                email = oAuth2User.getAttribute(EMAIL_ATTRIBUTE);
                username = oAuth2User.getAttribute("login");
                if (email == null) {
                    email = username + "@github.local";
                }
                break;
            case "google", "facebook":
                email = oAuth2User.getAttribute(EMAIL_ATTRIBUTE);
                username = oAuth2User.getAttribute("name");
                break;
            default:
                throw new IllegalStateException("Unexpected provider: " + registrationId);
        }

        if (email == null || username == null) {
            throw new IllegalStateException("Missing user info from provider: " + registrationId);
        }

        if (userService.findByEmail(email).isEmpty()) {
            CreateUserDTO dto = new CreateUserDTO();
            dto.setUsername(username);
            dto.setEmail(email);
            dto.setPassword(UUID.randomUUID().toString());

            userService.save(dto);
        }
        Long userId = userService.findByEmail(email).get().getId();

        String jwt = jwtUtil.generateToken(email);
        boolean isMobileClient = isMobileOAuthClient(request);

        if (isMobileClient) {
            ResponseCookie clearCookie = ResponseCookie.from(MobileOAuth2ClientFilter.OAUTH_CLIENT_COOKIE, "")
                    .httpOnly(true)
                    .secure(request.isSecure())
                    .sameSite("Lax")
                    .path("/")
                    .maxAge(Duration.ZERO)
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, clearCookie.toString());
        }

        String baseTarget = isMobileClient
                ? mobileOAuthRedirectUri
                : frontendBaseUrl + "/oauth2-success";
        String redirectUrl = baseTarget + "?token=" + jwt + "&userId=" + userId;

        response.sendRedirect(redirectUrl);
    }

    private boolean isMobileOAuthClient(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return false;
        }
        return Arrays.stream(cookies)
                .filter(c -> MobileOAuth2ClientFilter.OAUTH_CLIENT_COOKIE.equals(c.getName()))
                .anyMatch(c -> MobileOAuth2ClientFilter.MOBILE_CLIENT_VALUE.equalsIgnoreCase(c.getValue()));
    }

}