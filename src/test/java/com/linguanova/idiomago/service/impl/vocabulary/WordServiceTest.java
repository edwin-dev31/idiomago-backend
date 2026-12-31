package com.linguanova.idiomago.service.impl.vocabulary;

import com.linguanova.idiomago.persistence.entity.vocabulary.WordEntity;
import com.linguanova.idiomago.persistence.repository.vocabulary.IWordRepository;
import com.linguanova.idiomago.presentation.dto.word.CreateWordDTO;
import com.linguanova.idiomago.presentation.dto.word.WordDTO;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import com.linguanova.idiomago.util.mapper.impl.word.CreateWordMapper;
import com.linguanova.idiomago.util.mapper.impl.word.WordMapper;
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
class WordServiceTest {

    @Mock
    private IWordRepository repository;
    @Mock
    private WordMapper mapper;
    @Mock
    private CreateWordMapper createMapper;

    private WordService service;

    @BeforeEach
    void setUp() {
        service = new WordService(repository, mapper, createMapper);
    }

    @Test
    void getAllAndGetById_returnMappedWords() {
        WordEntity entity = new WordEntity();
        WordDTO dto = new WordDTO();
        when(repository.findAll()).thenReturn(List.of(entity));
        when(mapper.mapToList(List.of(entity))).thenReturn(List.of(dto));
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(mapper.mapTo(entity)).thenReturn(dto);

        assertEquals(1, service.getAll().size());
        assertTrue(service.getById(1L).isPresent());
    }

    @Test
    void save_mapsAndPersistsWord() {
        CreateWordDTO createDto = new CreateWordDTO();
        WordEntity entity = new WordEntity();
        WordDTO expected = new WordDTO();

        when(createMapper.mapFrom(createDto)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.mapTo(entity)).thenReturn(expected);

        assertSame(expected, service.save(createDto));
    }

    @Test
    void update_updatesWordName() {
        WordEntity existing = new WordEntity();
        existing.setName("old");
        CreateWordDTO details = new CreateWordDTO();
        details.setName("updated");
        WordDTO expected = new WordDTO();

        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);
        when(mapper.mapTo(existing)).thenReturn(expected);

        assertSame(expected, service.update(1L, details));
        assertEquals("updated", existing.getName());
    }

    @Test
    void update_throwsWhenNotFound() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.update(9L, new CreateWordDTO()));
    }

    @Test
    void delete_delegatesToRepository() {
        service.delete(4L);
        verify(repository).deleteById(4L);
    }
}
