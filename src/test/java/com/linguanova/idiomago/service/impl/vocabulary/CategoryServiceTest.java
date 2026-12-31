package com.linguanova.idiomago.service.impl.vocabulary;

import com.linguanova.idiomago.persistence.entity.vocabulary.CategoryEntity;
import com.linguanova.idiomago.persistence.repository.vocabulary.ICategoryRepository;
import com.linguanova.idiomago.presentation.dto.category.CategoryDTO;
import com.linguanova.idiomago.presentation.dto.category.CreateCategotyDTO;
import com.linguanova.idiomago.util.exception.DuplicateResourceException;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import com.linguanova.idiomago.util.mapper.impl.category.CategoryMapper;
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
class CategoryServiceTest {

    @Mock
    private ICategoryRepository repository;
    @Mock
    private CategoryMapper mapper;

    private CategoryService service;

    @BeforeEach
    void setUp() {
        service = new CategoryService(repository, mapper);
    }

    @Test
    void getAll_returnsMappedCategories() {
        CategoryEntity entity = new CategoryEntity();
        CategoryDTO dto = new CategoryDTO();
        when(repository.findAll()).thenReturn(List.of(entity));
        when(mapper.mapToList(List.of(entity))).thenReturn(List.of(dto));

        List<CategoryDTO> result = service.getAll();

        assertEquals(1, result.size());
        assertSame(dto, result.get(0));
    }

    @Test
    void getById_returnsDtoWhenFound() {
        CategoryEntity entity = new CategoryEntity();
        CategoryDTO dto = new CategoryDTO();
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(mapper.mapTo(entity)).thenReturn(dto);

        assertSame(dto, service.getById(1L));
    }

    @Test
    void getById_throwsWhenNotFound() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getById(42L));
    }

    @Test
    void save_persistsNewCategory() {
        CreateCategotyDTO createDto = new CreateCategotyDTO();
        CategoryEntity entity = new CategoryEntity();
        entity.setName("Travel");
        CategoryDTO expected = new CategoryDTO();

        when(mapper.mapFrom(createDto)).thenReturn(entity);
        when(repository.existsByName("Travel")).thenReturn(false);
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.mapTo(entity)).thenReturn(expected);

        assertSame(expected, service.save(createDto));
        verify(repository).save(entity);
    }

    @Test
    void save_throwsDuplicateWhenNameExists() {
        CreateCategotyDTO createDto = new CreateCategotyDTO();
        CategoryEntity entity = new CategoryEntity();
        entity.setName("Travel");

        when(mapper.mapFrom(createDto)).thenReturn(entity);
        when(repository.existsByName("Travel")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> service.save(createDto));
        verify(repository, never()).save(any());
    }

    @Test
    void delete_delegatesToRepository() {
        service.delete(7L);
        verify(repository).deleteById(7L);
    }
}
