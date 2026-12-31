package com.linguanova.idiomago.service.impl.vocabulary;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.external.images.UnsplashService;
import com.linguanova.idiomago.external.words.AIWordTranslationService;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordTranslationEntity;
import com.linguanova.idiomago.persistence.repository.vocabulary.ITranslationView;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordTransalationRepository;
import com.linguanova.idiomago.persistence.view.TranslationView;
import com.linguanova.idiomago.util.enums.Visibility;
import com.linguanova.idiomago.util.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TranslationViewServiceTest {

	@Mock
	private ITranslationView repository;
	@Mock
	private IWordTransalationRepository wordTranslationRepository;
	@Mock
	private AIWordTranslationService aiWordTranslationService;
	@Mock
	private UnsplashService unsplashService;
	@Mock
	private AuthenticatedUserService authenticatedUserService;

	private TranslationViewService service;

	@BeforeEach
	void setUp() {
		service = new TranslationViewService(
				repository,
				wordTranslationRepository,
				aiWordTranslationService,
				unsplashService,
				authenticatedUserService);
	}

	@Test
	void findAll_queriesOnlyPublicTranslations() {
		TranslationView view = new TranslationView();
		when(repository.findByVisibility(Visibility.PUBLIC)).thenReturn(List.of(view));

		List<TranslationView> result = service.findAll();

		assertEquals(1, result.size());
		verify(repository).findByVisibility(Visibility.PUBLIC);
	}

	@Test
	void findToFavorite_authenticatedUser_includesPublicAndOwnWords() {
		UserEntity user = new UserEntity();
		user.setId(5L);

		when(authenticatedUserService.getCurrentUserOptional()).thenReturn(Optional.of(user));
		when(repository.findByVisibilityOrUserId(Visibility.PUBLIC, 5L)).thenReturn(List.of());

		service.findToFavorite();

		verify(repository).findByVisibilityOrUserId(Visibility.PUBLIC, 5L);
	}

	@Test
	void findToFavorite_anonymousUser_queriesOnlyPublic() {
		when(authenticatedUserService.getCurrentUserOptional()).thenReturn(Optional.empty());
		when(repository.findByVisibility(Visibility.PUBLIC)).thenReturn(List.of());

		service.findToFavorite();

		verify(repository).findByVisibility(Visibility.PUBLIC);
	}

	@Test
	void searchByPartialWord_filtersByPublicVisibility() {
		when(repository.findByTranslatedWordContainingIgnoreCaseAndVisibility("cat", Visibility.PUBLIC))
				.thenReturn(List.of());

		service.searchByPartialWord("cat");

		verify(repository).findByTranslatedWordContainingIgnoreCaseAndVisibility("cat", Visibility.PUBLIC);
	}

	@Test
	void changeImages_owner_updatesImageUrl() {
		UserEntity owner = new UserEntity();
		owner.setId(3L);
		WordEntity word = new WordEntity();
		word.setName("mountain");

		WordTranslationEntity entity = new WordTranslationEntity();
		entity.setId(20L);
		entity.setUser(owner);
		entity.setWord(word);

		when(wordTranslationRepository.findById(20L)).thenReturn(Optional.of(entity));
		when(unsplashService.getImageUrlForWord("mountain")).thenReturn("https://unsplash.test/mountain.jpg");

		String newUrl = service.changeImages(20L);

		assertEquals("https://unsplash.test/mountain.jpg", newUrl);
		verify(authenticatedUserService).requireSameUser(3L);
		verify(wordTranslationRepository).save(entity);
	}

	@Test
	void changeImages_nonOwner_throwsUnauthorized() {
		UserEntity owner = new UserEntity();
		owner.setId(3L);
		WordTranslationEntity entity = new WordTranslationEntity();
		entity.setId(20L);
		entity.setUser(owner);

		when(wordTranslationRepository.findById(20L)).thenReturn(Optional.of(entity));
		doThrow(new UnauthorizedException("Forbidden")).when(authenticatedUserService).requireSameUser(3L);

		assertThrows(UnauthorizedException.class, () -> service.changeImages(20L));
		verify(wordTranslationRepository, never()).save(any());
	}
}
