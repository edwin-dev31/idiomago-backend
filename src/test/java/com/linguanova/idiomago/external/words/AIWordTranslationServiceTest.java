package com.linguanova.idiomago.external.words;

import com.linguanova.idiomago.external.images.UnsplashService;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordTranslationEntity;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.wordTranslation.SaveMultipleWordTranslationDTO;
import com.linguanova.idiomago.presentation.dto.wordTranslation.SaveSingleWordTranslationDTO;
import com.linguanova.idiomago.service.impl.vocabulary.WordTranslationService;
import com.linguanova.idiomago.util.enums.Visibility;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIWordTranslationServiceTest {

    @Mock
    private OpenAIService openAIService;
    @Mock
    private UnsplashService unsplashService;
    @Mock
    private IUserRepository userRepository;
    @Mock
    private WordTranslationService wordTranslationService;

    private AIWordTranslationService service;

    @BeforeEach
    void setUp() {
        service = new AIWordTranslationService(
                openAIService, unsplashService, userRepository, wordTranslationService);
    }

    @Test
    void getOrThrowUser_returnsUserWhenFound() {
        UserEntity user = new UserEntity();
        user.setId(5L);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        assertSame(user, service.getOrThrowUser(5L));
    }

    @Test
    void getOrThrowUser_throwsWhenMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getOrThrowUser(99L));
    }

    @Test
    void saveMultipleWordsIA_callsOpenAIUnsplashAndSavesPublicTranslation() {
        UserEntity user = new UserEntity();
        user.setId(1L);
        SaveMultipleWordTranslationDTO dto = new SaveMultipleWordTranslationDTO();
        dto.setUserId(1L);
        dto.setWord("apple");
        dto.setLanguageCode("es");
        dto.setCategoryId(2L);

        IAResponse iaResponse = new IAResponse("manzana", "I eat an apple.", "A sweet fruit");
        WordTranslationEntity saved = new WordTranslationEntity();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(openAIService.getWordExplanation("apple", "es")).thenReturn(iaResponse);
        when(unsplashService.getImageUrlForWord("apple")).thenReturn("https://img.example/apple.jpg");
        when(wordTranslationService.saveTranslationFull(
                user, "apple", "manzana", "I eat an apple.", "A sweet fruit",
                "es", 2L, "https://img.example/apple.jpg", Visibility.PUBLIC))
                .thenReturn(saved);

        WordTranslationEntity result = service.saveMultipleWordsIA(dto);

        assertSame(saved, result);
        verify(openAIService).getWordExplanation("apple", "es");
        verify(unsplashService).getImageUrlForWord("apple");
    }

    @Test
    void saveSingleWords_defaultsToPublicVisibilityWhenNull() {
        UserEntity user = new UserEntity();
        user.setId(3L);
        SaveSingleWordTranslationDTO dto = new SaveSingleWordTranslationDTO();
        dto.setUser(3L);
        dto.setWord("book");
        dto.setExample("Read a book.");
        dto.setDescription("Written work");
        dto.setLanguageCode("en");
        dto.setCategoryId(4L);
        dto.setVisibility(null);

        WordTranslationEntity saved = new WordTranslationEntity();
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(unsplashService.getImageUrlForWord("book")).thenReturn("https://img.example/book.jpg");
        when(wordTranslationService.saveTranslationFull(
                user, "book", "book", "Read a book.", "Written work",
                "en", 4L, "https://img.example/book.jpg", Visibility.PUBLIC))
                .thenReturn(saved);

        assertSame(saved, service.saveSingleWords(dto));
    }

    @Test
    void saveSingleWords_preservesPrivateVisibility() {
        UserEntity user = new UserEntity();
        user.setId(3L);
        SaveSingleWordTranslationDTO dto = new SaveSingleWordTranslationDTO();
        dto.setUser(3L);
        dto.setWord("secret");
        dto.setExample("Keep a secret.");
        dto.setDescription("Private note");
        dto.setLanguageCode("en");
        dto.setCategoryId(4L);
        dto.setVisibility(Visibility.PRIVATE);

        WordTranslationEntity saved = new WordTranslationEntity();
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(unsplashService.getImageUrlForWord("secret")).thenReturn(null);
        when(wordTranslationService.saveTranslationFull(
                user, "secret", "secret", "Keep a secret.", "Private note",
                "en", 4L, null, Visibility.PRIVATE))
                .thenReturn(saved);

        assertSame(saved, service.saveSingleWords(dto));
    }
}
