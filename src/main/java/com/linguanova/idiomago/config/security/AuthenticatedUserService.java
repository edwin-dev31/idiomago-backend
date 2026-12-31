package com.linguanova.idiomago.config.security;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.util.exception.UnauthorizedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthenticatedUserService {

	private final IUserRepository userRepository;

	public AuthenticatedUserService(IUserRepository userRepository) {
		this.userRepository = userRepository;
	}

	public Optional<UserEntity> getCurrentUserOptional() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null
				|| !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			return Optional.empty();
		}
		String email = authentication.getName();
		if (email == null || email.isBlank()) {
			return Optional.empty();
		}
		return userRepository.findByEmail(email);
	}

	public UserEntity getCurrentUser() {
		return getCurrentUserOptional()
			.orElseThrow(() -> new UnauthorizedException("Authentication required."));
	}

	public Long getCurrentUserId() {
		return getCurrentUser().getId();
	}

	public void requireSameUser(Long targetUserId) {
		Long currentUserId = getCurrentUserId();
		if (targetUserId == null || !currentUserId.equals(targetUserId)) {
			throw new UnauthorizedException("You are not authorized to access or modify this resource.");
		}
	}
}
