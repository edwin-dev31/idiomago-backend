package com.linguanova.idiomago.service.impl.vocabulary;

import com.linguanova.idiomago.external.language.LanguageApiClient;
import com.linguanova.idiomago.persistence.entity.vocabulary.LanguageEntity;
import com.linguanova.idiomago.persistence.repository.vocabulary.ILanguageRepository;
import com.linguanova.idiomago.presentation.dto.language.CreateLanguageDTO;
import com.linguanova.idiomago.util.mapper.impl.language.CreateLanguageMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LanguageServiceTest {

    @Mock
    private ILanguageRepository repository;
    @Mock
    private CreateLanguageMapper mapper;
    @Mock
    private LanguageApiClient languageApiClient;

    private LanguageService service;

    @BeforeEach
    void setUp() {
        service = new LanguageService(repository, mapper, languageApiClient);
    }

    @Test
    void getAllAndGetById_delegateToRepository() {
        LanguageEntity en = new LanguageEntity();
        en.setCode("en");
        when(repository.findAll()).thenReturn(List.of(en));
        when(repository.findById(1L)).thenReturn(Optional.of(en));

        assertEquals(1, service.getAll().size());
        assertTrue(service.getById(1L).isPresent());
    }

    @Test
    void update_updatesNameWhenFound() {
        LanguageEntity existing = new LanguageEntity();
        existing.setName("Old");
        LanguageEntity details = new LanguageEntity();
        details.setName("English");

        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        LanguageEntity updated = service.update(1L, details);

        assertEquals("English", updated.getName());
    }

    @Test
    void update_throwsWhenNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> service.update(99L, new LanguageEntity()));
    }

    @Test
    void importLanguages_skipsExistingCodesAndSavesOnlyNewOnes() {
        LanguageEntity existingEn = new LanguageEntity();
        existingEn.setCode("en");
        existingEn.setName("English");

        when(languageApiClient.fetchLanguagesFromExternalApi()).thenReturn(List.of(
                Map.of("code", "en", "name", "English"),
                Map.of("code", "fr", "name", "French")
        ));
        when(repository.findAll()).thenReturn(List.of(existingEn));

        LanguageEntity newFr = new LanguageEntity();
        newFr.setCode("fr");
        newFr.setName("French");
        when(mapper.mapFrom(any(CreateLanguageDTO.class))).thenReturn(newFr);

        service.importLanguages();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<LanguageEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("fr", captor.getValue().get(0).getCode());
    }

    @Test
    void delete_delegatesToRepository() {
        service.delete(3L);
        verify(repository).deleteById(3L);
    }
}
