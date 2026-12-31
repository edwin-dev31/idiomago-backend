package com.linguanova.idiomago.config.security;

import com.linguanova.idiomago.config.jwt.JwtUtil;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.service.impl.auth.UserService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OAuth2AuthenticationSuccessHandlerTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private UserService userService;

    private OAuth2AuthenticationSuccessHandler handler;

    @BeforeEach
    void setUp() {
        handler = new OAuth2AuthenticationSuccessHandler(
                jwtUtil,
                userService,
                "https://idiomago.example.com",
                "idiomago://oauth2-success"
        );
    }

    private OAuth2AuthenticationToken googleAuth(String email, String name) {
        DefaultOAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                Map.of("email", email, "name", name),
                "email"
        );
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
    }

    @Test
    void onAuthenticationSuccess_redirectsToWebFrontendByDefault() throws Exception {
        UserEntity user = new UserEntity();
        user.setId(42L);
        when(userService.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken("ana@example.com")).thenReturn("jwt-123");

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, googleAuth("ana@example.com", "Ana"));

        assertEquals("https://idiomago.example.com/oauth2-success?token=jwt-123&userId=42", response.getRedirectedUrl());
    }

    @Test
    void onAuthenticationSuccess_redirectsToMobileDeepLinkWhenMobileCookiePresent() throws Exception {
        UserEntity user = new UserEntity();
        user.setId(99L);
        when(userService.findByEmail("bob@example.com")).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken("bob@example.com")).thenReturn("jwt-mobile");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(MobileOAuth2ClientFilter.OAUTH_CLIENT_COOKIE, MobileOAuth2ClientFilter.MOBILE_CLIENT_VALUE));
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(request, response, googleAuth("bob@example.com", "Bob"));

        assertEquals("idiomago://oauth2-success?token=jwt-mobile&userId=99", response.getRedirectedUrl());
        String setCookie = response.getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("Max-Age=0"));
    }

    @Test
    void mobileOAuth2ClientFilter_setsAndClearsCookieCorrectly() throws Exception {
        MobileOAuth2ClientFilter filter = new MobileOAuth2ClientFilter();

        MockHttpServletRequest mobileReq = new MockHttpServletRequest("GET", "/oauth2/authorization/google");
        mobileReq.setServletPath("/oauth2/authorization/google");
        mobileReq.setParameter("client", "mobile");
        MockHttpServletResponse mobileRes = new MockHttpServletResponse();

        filter.doFilter(mobileReq, mobileRes, new MockFilterChain());
        String mobileCookie = mobileRes.getHeader("Set-Cookie");
        assertNotNull(mobileCookie);
        assertTrue(mobileCookie.contains("IDIOMAGO_OAUTH_CLIENT=mobile"));

        MockHttpServletRequest webReq = new MockHttpServletRequest("GET", "/oauth2/authorization/google");
        webReq.setServletPath("/oauth2/authorization/google");
        MockHttpServletResponse webRes = new MockHttpServletResponse();

        filter.doFilter(webReq, webRes, new MockFilterChain());
        String webCookie = webRes.getHeader("Set-Cookie");
        assertNotNull(webCookie);
        assertTrue(webCookie.contains("Max-Age=0"));
    }
}
