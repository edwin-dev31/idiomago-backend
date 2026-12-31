package com.linguanova.idiomago.presentation.controller.auth;

import com.linguanova.idiomago.service.impl.auth.UserService;

import com.linguanova.idiomago.config.jwt.JwtUtil;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.presentation.dto.auth.AuthRequest;
import com.linguanova.idiomago.presentation.dto.auth.AuthResponse;
import com.linguanova.idiomago.presentation.dto.user.CreateUserDTO;
import com.linguanova.idiomago.presentation.dto.user.UserDTO;
import com.linguanova.idiomago.presentation.dto.user.UserUpdateDTO;
import com.linguanova.idiomago.service.impl.auth.EmailVerificationService;
import com.linguanova.idiomago.service.interfaces.IUserService;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import com.linguanova.idiomago.util.mapper.impl.user.UpdateUserMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthenticationManager authManager;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private UserDetailsService userDetailsService;
    @Mock
    private IUserService userService;
    @Mock
    private EmailVerificationService emailVerificationService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UpdateUserMapper updateUserMapper;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController(
                authManager, jwtUtil, userDetailsService, userService,
                emailVerificationService, passwordEncoder, updateUserMapper,
                "https://idiomago.app");
    }

    @Test
    void login_returnsJwtForVerifiedUser() {
        UserEntity user = new UserEntity();
        user.setId(7L);
        user.setEmail("a@b.com");
        user.setVerified(true);

        AuthRequest req = new AuthRequest();
        req.setEmail("a@b.com");
        req.setPassword("secret");

        UserDetails details = new User("a@b.com", "hashed", List.of());
        when(userService.findByEmail("a@b.com")).thenReturn(Optional.of(user));
        when(userDetailsService.loadUserByUsername("a@b.com")).thenReturn(details);
        when(jwtUtil.generateToken("a@b.com")).thenReturn("jwt-123");

        ResponseEntity<Object> res = controller.login(req);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        AuthResponse body = assertInstanceOf(AuthResponse.class, res.getBody());
        assertEquals(7L, body.getUserId());
        assertEquals("jwt-123", body.getToken());
        verify(authManager).authenticate(any());
    }

    @Test
    void login_returns403WhenUserNotVerified() {
        UserEntity user = new UserEntity();
        user.setEmail("a@b.com");
        user.setVerified(false);

        AuthRequest req = new AuthRequest();
        req.setEmail("a@b.com");
        req.setPassword("secret");
        when(userService.findByEmail("a@b.com")).thenReturn(Optional.of(user));

        ResponseEntity<Object> res = controller.login(req);

        assertEquals(HttpStatus.FORBIDDEN, res.getStatusCode());
        verifyNoInteractions(authManager);
    }

    @Test
    void login_throwsWhenUserNotFound() {
        AuthRequest req = new AuthRequest();
        req.setEmail("missing@b.com");
        when(userService.findByEmail("missing@b.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> controller.login(req));
    }

    @Test
    void register_savesNewUserAndSendsVerificationEmail() {
        CreateUserDTO dto = new CreateUserDTO();
        dto.setEmail("new@b.com");
        dto.setUsername("neo");
        when(userService.findByEmail("new@b.com")).thenReturn(Optional.empty());
        when(userService.save(dto)).thenReturn(new UserDTO());
        when(jwtUtil.generateToken("new@b.com")).thenReturn("tok-1");

        ResponseEntity<Map<String, String>> res = controller.register(dto);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(emailVerificationService).sendVerificationEmail("new@b.com", "neo", "tok-1");
    }

    @Test
    void register_returns400ForExistingVerifiedUser() {
        UserEntity existing = new UserEntity();
        existing.setEmail("ok@b.com");
        existing.setVerified(true);

        CreateUserDTO dto = new CreateUserDTO();
        dto.setEmail("ok@b.com");
        when(userService.findByEmail("ok@b.com")).thenReturn(Optional.of(existing));

        ResponseEntity<Map<String, String>> res = controller.register(dto);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        verifyNoInteractions(emailVerificationService);
    }

    @Test
    void register_resendsEmailForExistingUnverifiedUser() {
        UserEntity existing = new UserEntity();
        existing.setEmail("pending@b.com");
        existing.setUsername("pen");
        existing.setVerified(false);

        CreateUserDTO dto = new CreateUserDTO();
        dto.setEmail("pending@b.com");
        when(userService.findByEmail("pending@b.com")).thenReturn(Optional.of(existing));
        when(jwtUtil.generateToken("pending@b.com")).thenReturn("tok-resend");

        ResponseEntity<Map<String, String>> res = controller.register(dto);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(emailVerificationService).sendVerificationEmail("pending@b.com", "pen", "tok-resend");
        verify(userService, never()).save(any());
    }

    @Test
    void verifyEmail_redirectsForInvalidAlreadyAndSuccessStates() {
        when(jwtUtil.validateToken("bad")).thenReturn(false);
        ResponseEntity<Map<String, String>> invalid = controller.verifyEmail("bad");
        assertEquals(302, invalid.getStatusCode().value());
        assertEquals("https://idiomago.app/email-verification?status=invalid", invalid.getHeaders().getFirst("Location"));

        UserEntity alreadyUser = new UserEntity();
        alreadyUser.setVerified(true);
        when(jwtUtil.validateToken("already-tok")).thenReturn(true);
        when(jwtUtil.extractEmail("already-tok")).thenReturn("already@b.com");
        when(userService.findByEmail("already@b.com")).thenReturn(Optional.of(alreadyUser));

        ResponseEntity<Map<String, String>> already = controller.verifyEmail("already-tok");
        assertEquals("https://idiomago.app/email-verification?status=already", already.getHeaders().getFirst("Location"));

        UserEntity pending = new UserEntity();
        pending.setId(9L);
        pending.setVerified(false);
        UserUpdateDTO mappedUpdate = new UserUpdateDTO();
        when(jwtUtil.validateToken("good-tok")).thenReturn(true);
        when(jwtUtil.extractEmail("good-tok")).thenReturn("good@b.com");
        when(userService.findByEmail("good@b.com")).thenReturn(Optional.of(pending));
        when(updateUserMapper.mapTo(pending)).thenReturn(mappedUpdate);

        ResponseEntity<Map<String, String>> success = controller.verifyEmail("good-tok");
        assertEquals("https://idiomago.app/email-verification?status=success", success.getHeaders().getFirst("Location"));
        assertTrue(pending.getVerified());
        verify(userService).update(9L, mappedUpdate);
    }

    @Test
    void logout_returnsOkMessage() {
        ResponseEntity<Map<String, String>> res = controller.logout(mock(HttpServletResponse.class));
        assertEquals(HttpStatus.OK, res.getStatusCode());
    }
}
