package com.linguanova.idiomago.config.jwt;

import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

	@Mock
	private JwtUtil jwtUtil;

	@Mock
	private UserDetailsService userDetailsService;

	@Mock
	private FilterChain filterChain;

	private JwtAuthenticationFilter filter;

	@BeforeEach
	void setUp() {
		SecurityContextHolder.clearContext();
		filter = new JwtAuthenticationFilter(jwtUtil, userDetailsService);
	}

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void doFilterInternal_validBearerToken_setsAuthentication() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/view");
		request.addHeader("Authorization", "Bearer valid-token");
		MockHttpServletResponse response = new MockHttpServletResponse();

		UserDetails userDetails = User.withUsername("alice@idiomago.com")
				.password("encoded")
				.roles("USER")
				.build();

		when(jwtUtil.validateToken("valid-token")).thenReturn(true);
		when(jwtUtil.extractEmail("valid-token")).thenReturn("alice@idiomago.com");
		when(userDetailsService.loadUserByUsername("alice@idiomago.com")).thenReturn(userDetails);

		filter.doFilterInternal(request, response, filterChain);

		assertNotNull(SecurityContextHolder.getContext().getAuthentication());
		assertEquals("alice@idiomago.com", SecurityContextHolder.getContext().getAuthentication().getName());
		verify(filterChain).doFilter(request, response);
	}

	@Test
	void doFilterInternal_invalidToken_doesNotThrowAndLeavesContextEmpty() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/view");
		request.addHeader("Authorization", "Bearer broken-token");
		MockHttpServletResponse response = new MockHttpServletResponse();

		when(jwtUtil.validateToken("broken-token")).thenThrow(new MalformedJwtException("bad token"));

		assertDoesNotThrow(() -> filter.doFilterInternal(request, response, filterChain));
		assertNull(SecurityContextHolder.getContext().getAuthentication());
		verify(filterChain).doFilter(request, response);
	}

	@Test
	void doFilterInternal_unknownUser_clearsContextAndContinuesChain() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/view");
		request.addHeader("Authorization", "Bearer valid-token");
		MockHttpServletResponse response = new MockHttpServletResponse();

		when(jwtUtil.validateToken("valid-token")).thenReturn(true);
		when(jwtUtil.extractEmail("valid-token")).thenReturn("ghost@idiomago.com");
		when(userDetailsService.loadUserByUsername("ghost@idiomago.com"))
				.thenThrow(new UsernameNotFoundException("Not found"));

		assertDoesNotThrow(() -> filter.doFilterInternal(request, response, filterChain));
		assertNull(SecurityContextHolder.getContext().getAuthentication());
		verify(filterChain).doFilter(request, response);
	}

	@Test
	void doFilterInternal_noAuthorizationHeader_continuesChain() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/translations");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilterInternal(request, response, filterChain);

		assertNull(SecurityContextHolder.getContext().getAuthentication());
		verifyNoInteractions(jwtUtil, userDetailsService);
		verify(filterChain).doFilter(request, response);
	}
}
