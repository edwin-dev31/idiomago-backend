package com.linguanova.idiomago.config.security;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.util.exception.UnauthorizedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticatedUserServiceTest {

	@Mock
	private IUserRepository userRepository;

	private AuthenticatedUserService service;

	@BeforeEach
	void setUp() {
		SecurityContextHolder.clearContext();
		service = new AuthenticatedUserService(userRepository);
	}

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void getCurrentUserId_authenticatedUser_returnsId() {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("alice@idiomago.com", null, AuthorityUtils.createAuthorityList("ROLE_USER")));

		UserEntity user = new UserEntity();
		user.setId(42L);
		user.setEmail("alice@idiomago.com");

		when(userRepository.findByEmail("alice@idiomago.com")).thenReturn(Optional.of(user));

		assertEquals(42L, service.getCurrentUserId());
	}

	@Test
	void getCurrentUser_unauthenticatedOrAnonymous_throwsUnauthorized() {
		assertThrows(UnauthorizedException.class, () -> service.getCurrentUser());

		SecurityContextHolder.getContext().setAuthentication(
				new AnonymousAuthenticationToken("key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

		assertThrows(UnauthorizedException.class, () -> service.getCurrentUser());
	}

	@Test
	void requireSameUser_matchingId_succeedsAndDifferentId_throwsUnauthorized() {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken("alice@idiomago.com", null, AuthorityUtils.createAuthorityList("ROLE_USER")));

		UserEntity user = new UserEntity();
		user.setId(10L);
		user.setEmail("alice@idiomago.com");

		when(userRepository.findByEmail("alice@idiomago.com")).thenReturn(Optional.of(user));

		assertDoesNotThrow(() -> service.requireSameUser(10L));
		assertThrows(UnauthorizedException.class, () -> service.requireSameUser(99L));
		assertThrows(UnauthorizedException.class, () -> service.requireSameUser(null));
	}
}
