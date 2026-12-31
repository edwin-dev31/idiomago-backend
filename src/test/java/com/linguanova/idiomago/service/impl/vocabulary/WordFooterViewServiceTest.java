package com.linguanova.idiomago.service.impl.vocabulary;

import com.linguanova.idiomago.persistence.repository.vocabulary.IWordFooterView;
import com.linguanova.idiomago.persistence.view.WordFooterView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WordFooterViewServiceTest {

    @Mock
    private IWordFooterView repository;

    private WordFooterViewService service;

    @BeforeEach
    void setUp() {
        service = new WordFooterViewService(repository);
    }

    @Test
    void findAllAndFindById_delegateToRepository() {
        WordFooterView view = new WordFooterView();
        when(repository.findAll()).thenReturn(List.of(view));
        when(repository.findById(1L)).thenReturn(Optional.of(view));

        assertEquals(1, service.findAll().size());
        assertTrue(service.findById(1L).isPresent());
    }
}
