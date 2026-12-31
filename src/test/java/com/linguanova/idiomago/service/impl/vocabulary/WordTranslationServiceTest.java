package com.linguanova.idiomago.service.impl.vocabulary;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordTranslationEntity;
import com.linguanova.idiomago.persistence.repository.vocabulary.ICategoryRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.ILanguageRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordTransalationRepository;
import com.linguanova.idiomago.presentation.dto.wordTranslation.UpdateWordTranslationDTO;
import com.linguanova.idiomago.presentation.dto.wordTranslation.WordTranslationDTO;
import com.linguanova.idiomago.util.enums.Visibility;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import com.linguanova.idiomago.util.exception.UnauthorizedException;
import com.linguanova.idiomago.util.mapper.impl.wordTranslation.CreateWordTranslationMapper;
import com.linguanova.idiomago.util.mapper.impl.wordTranslation.WordTranslationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WordTranslationServiceTest {

	@Mock
	private IWordTransalationRepository repository;
	@Mock
	private IWordRepository wordRepository;
	@Mock
	private ILanguageRepository languageRepository;
	@Mock
	private ICategoryRepository categoryRepository;
	@Mock
	private WordTranslationMapper mapper;
	@Mock
	private CreateWordTranslationMapper createMapper;

	private WordTranslationService service;

	@BeforeEach
	void setUp() {
		service = new WordTranslationService(
				repository, wordRepository, languageRepository, categoryRepository, mapper, createMapper);
	}

	@Test
	void update_ownerCanUpdateTranslation() {
		UpdateWordTranslationDTO dto = new UpdateWordTranslationDTO();
		dto.setUserId(1L);
		dto.setTranslatedWord("Perro");
		dto.setTranslatedExample("El perro corre.");
		dto.setTranslatedDescription("Animal doméstico");

		WordTranslationEntity existing = new WordTranslationEntity();
		existing.setId(10L);
		existing.setImageUrl("https://img.example/dog.jpg");

		when(repository.existsByIdAndUserId(10L, 1L)).thenReturn(true);
		when(repository.findById(10L)).thenReturn(Optional.of(existing));
		when(repository.save(existing)).thenReturn(existing);

		WordTranslationDTO result = service.update(10L, dto);

		assertEquals(10L, result.getId());
		assertEquals("Perro", result.getTranslatedWord());
		assertEquals("El perro corre.", result.getTranslatedExample());
		assertEquals("Animal doméstico", result.getTranslatedDescription());
		verify(repository).save(existing);
	}

	@Test
	void update_nonOwner_throwsUnauthorized() {
		UpdateWordTranslationDTO dto = new UpdateWordTranslationDTO();
		dto.setUserId(2L);

		when(repository.existsByIdAndUserId(10L, 2L)).thenReturn(false);

		assertThrows(UnauthorizedException.class, () -> service.update(10L, dto));
		verify(repository, never()).save(any());
	}

	@Test
	void delete_nonOwner_throwsUnauthorized() {
		when(repository.existsByIdAndUserId(10L, 2L)).thenReturn(false);

		assertThrows(UnauthorizedException.class, () -> service.delete(10L, 2L));
		verify(repository, never()).deleteById(any());
	}

	@Test
	void delete_owner_deletesTranslation() {
		when(repository.existsByIdAndUserId(10L, 1L)).thenReturn(true);
		when(repository.existsById(10L)).thenReturn(true);

		service.delete(10L, 1L);

		verify(repository).deleteById(10L);
	}

	@Test
	void saveTranslationFull_missingLanguage_throwsResourceNotFound() {
		UserEntity user = new UserEntity();
		user.setId(1L);
		WordEntity word = new WordEntity();
		word.setId(5L);
		word.setName("dog");

		when(wordRepository.findByNameIgnoreCase("dog")).thenReturn(Optional.of(word));
		when(languageRepository.findByCode("xx")).thenReturn(null);

		assertThrows(ResourceNotFoundException.class, () ->
				service.saveTranslationFull(user, "dog", "perro", "ex", "desc", "xx", 1L, null, Visibility.PUBLIC));
	}
}
