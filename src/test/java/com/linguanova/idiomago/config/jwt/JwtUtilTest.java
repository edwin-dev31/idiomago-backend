package com.linguanova.idiomago.config.jwt;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

	private static final String VALID_SECRET = "this-is-a-secure-256-bit-secret-key-for-idiomago-tests";

	@Test
	void generateAndValidateToken_validToken_extractsEmail() {
		JwtUtil jwtUtil = new JwtUtil(VALID_SECRET, 60_000L);

		String token = jwtUtil.generateToken("user@idiomago.com");

		assertNotNull(token);
		assertTrue(jwtUtil.validateToken(token));
		assertEquals("user@idiomago.com", jwtUtil.extractEmail(token));
	}

	@Test
	void validateToken_expiredToken_returnsFalse() {
		JwtUtil jwtUtil = new JwtUtil(VALID_SECRET, -1_000L);

		String expiredToken = jwtUtil.generateToken("user@idiomago.com");

		assertFalse(jwtUtil.validateToken(expiredToken));
	}

	@Test
	void validateToken_signedWithDifferentSecret_returnsFalse() {
		JwtUtil issuer = new JwtUtil(VALID_SECRET, 60_000L);
		JwtUtil verifier = new JwtUtil("another-completely-different-secret-key-at-least-32-bytes", 60_000L);

		String token = issuer.generateToken("user@idiomago.com");

		assertFalse(verifier.validateToken(token));
	}

	@Test
	void validateToken_malformedOrNullToken_returnsFalse() {
		JwtUtil jwtUtil = new JwtUtil(VALID_SECRET, 60_000L);

		assertFalse(jwtUtil.validateToken("not.a.jwt"));
		assertFalse(jwtUtil.validateToken(""));
		assertFalse(jwtUtil.validateToken(null));
	}

	@Test
	void constructor_shortOrNullSecret_throwsIllegalStateException() {
		assertThrows(IllegalStateException.class, () -> new JwtUtil("too-short", 60_000L));
		assertThrows(IllegalStateException.class, () -> new JwtUtil(null, 60_000L));
	}
}
