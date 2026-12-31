package com.linguanova.idiomago.service.impl.engagement;

import com.linguanova.idiomago.persistence.entity.engagement.FavoriteEntity;
import com.linguanova.idiomago.persistence.entity.engagement.FavoriteId;
import com.linguanova.idiomago.persistence.entity.vocabulary.LanguageEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordEntity;
import com.linguanova.idiomago.persistence.entity.vocabulary.WordTranslationEntity;
import com.linguanova.idiomago.persistence.repository.engagement.IFavoriteRepository;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordTransalationRepository;
import com.linguanova.idiomago.presentation.dto.favorite.CreateFavoriteDTO;
import com.linguanova.idiomago.presentation.dto.favorite.FavoriteDTO;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import com.linguanova.idiomago.util.mapper.interfaces.favorite.IFavoriteMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private IFavoriteRepository repository;
    @Mock
    private IUserRepository userRepository;
    @Mock
    private IWordTransalationRepository wordTranslationRepository;
    @Mock
    private IFavoriteMapper mapper;
    @Mock
    private ILearningItemRepository learningItemRepository;

    private FavoriteService service;

    @BeforeEach
    void setUp() {
        service = new FavoriteService(
                repository,
                userRepository,
                wordTranslationRepository,
                mapper,
                learningItemRepository
        );
    }

    @Test
    void save_persistsFavoriteWithCompositeId() {
        CreateFavoriteDTO dto = new CreateFavoriteDTO();
        dto.setUserId(1L);
        dto.setWordTranslationId(10L);

        UserEntity user = new UserEntity();
        WordTranslationEntity wt = new WordTranslationEntity();
        FavoriteEntity entity = new FavoriteEntity();
        FavoriteDTO expected = new FavoriteDTO();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(wordTranslationRepository.findById(10L)).thenReturn(Optional.of(wt));
        when(mapper.mapFrom(dto, user, wt)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.mapTo(entity)).thenReturn(expected);

        FavoriteDTO result = service.save(dto);

        assertSame(expected, result);
        assertEquals(new FavoriteId(1L, 10L), entity.getId());
    }

    @Test
    void save_alsoAddsWordToUserVaultWhenNotAlreadyPresent() {
        CreateFavoriteDTO dto = new CreateFavoriteDTO();
        dto.setUserId(1L);
        dto.setWordTranslationId(10L);

        UserEntity user = new UserEntity();
        user.setId(1L);

        WordEntity word = new WordEntity();
        word.setName("serendipity");
        LanguageEntity lang = new LanguageEntity();
        lang.setCode("en");

        WordTranslationEntity wt = new WordTranslationEntity();
        wt.setWord(word);
        wt.setLanguage(lang);
        wt.setTranslatedWord("serendipia");
        wt.setTranslatedExample("Finding that book was pure serendipity.");

        FavoriteEntity entity = new FavoriteEntity();
        FavoriteDTO expected = new FavoriteDTO();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(wordTranslationRepository.findById(10L)).thenReturn(Optional.of(wt));
        when(mapper.mapFrom(dto, user, wt)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.mapTo(entity)).thenReturn(expected);
        when(learningItemRepository.existsByUserIdAndSourceTextIgnoreCase(1L, "serendipity"))
                .thenReturn(false);

        service.save(dto);

        verify(learningItemRepository).save(any(LearningItemEntity.class));
    }

    @Test
    void save_throwsWhenUserMissing() {
        CreateFavoriteDTO dto = new CreateFavoriteDTO();
        dto.setUserId(99L);
        dto.setWordTranslationId(10L);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.save(dto));
    }

    @Test
    void save_throwsWhenWordTranslationMissing() {
        CreateFavoriteDTO dto = new CreateFavoriteDTO();
        dto.setUserId(1L);
        dto.setWordTranslationId(99L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(new UserEntity()));
        when(wordTranslationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.save(dto));
    }

    @Test
    void delete_removesExistingFavorite() {
        FavoriteId id = new FavoriteId(1L, 2L);
        when(repository.existsById(id)).thenReturn(true);

        service.delete(1L, 2L);

        verify(repository).deleteById(id);
    }

    @Test
    void delete_throws404WhenFavoriteMissing() {
        FavoriteId id = new FavoriteId(1L, 2L);
        when(repository.existsById(id)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.delete(1L, 2L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getByUserId_returnsUserFavorites() {
        FavoriteEntity entity = new FavoriteEntity();
        FavoriteDTO dto = new FavoriteDTO();
        when(userRepository.findById(1L)).thenReturn(Optional.of(new UserEntity()));
        when(repository.findAllByUserId(1L)).thenReturn(List.of(entity));
        when(mapper.mapTo(entity)).thenReturn(dto);

        List<FavoriteDTO> result = service.getByUserId(1L);

        assertEquals(1, result.size());
        assertSame(dto, result.get(0));
    }

    @Test
    void getByUserId_throwsWhenUserMissing() {
        when(userRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getByUserId(5L));
    }
}
