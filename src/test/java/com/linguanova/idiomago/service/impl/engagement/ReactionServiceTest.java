package com.linguanova.idiomago.service.impl.engagement;

import com.linguanova.idiomago.persistence.entity.engagement.ReactionEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordTransalationRepository;
import com.linguanova.idiomago.persistence.repository.engagement.ReactionRepository;
import com.linguanova.idiomago.util.exception.UnauthorizedException;
import com.linguanova.idiomago.util.mapper.interfaces.reaction.IReactionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReactionServiceTest {

	@Mock
	private ReactionRepository reactionRepository;
	@Mock
	private IUserRepository userRepository;
	@Mock
	private IWordTransalationRepository wordTranslationRepository;
	@Mock
	private IReactionMapper mapper;

	private ReactionService service;

	@BeforeEach
	void setUp() {
		service = new ReactionService(reactionRepository, userRepository, wordTranslationRepository, mapper);
	}

	@Test
	void delete_owner_deletesAndReturnsTrue() {
		UserEntity owner = new UserEntity();
		owner.setId(7L);

		ReactionEntity reaction = new ReactionEntity();
		reaction.setId(100L);
		reaction.setUser(owner);

		when(reactionRepository.findById(100L)).thenReturn(Optional.of(reaction));

		assertTrue(service.delete(100L, 7L));
		verify(reactionRepository).delete(reaction);
	}

	@Test
	void delete_nonOwner_throwsUnauthorized() {
		UserEntity owner = new UserEntity();
		owner.setId(7L);

		ReactionEntity reaction = new ReactionEntity();
		reaction.setId(100L);
		reaction.setUser(owner);

		when(reactionRepository.findById(100L)).thenReturn(Optional.of(reaction));

		assertThrows(UnauthorizedException.class, () -> service.delete(100L, 99L));
		verify(reactionRepository, never()).delete(any());
	}

	@Test
	void delete_nonExistent_returnsFalse() {
		when(reactionRepository.findById(999L)).thenReturn(Optional.empty());

		assertFalse(service.delete(999L, 7L));
		verify(reactionRepository, never()).delete(any());
	}
}
