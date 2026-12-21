package com.linguanova.idiomago.presentation.controller;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.vault.CreateLearningItemDTO;
import com.linguanova.idiomago.presentation.dto.vault.LearningItemDTO;
import com.linguanova.idiomago.presentation.dto.vault.UpdateLearningItemDTO;
import com.linguanova.idiomago.service.impl.LearningItemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VaultItemControllerTest {

    @Mock
    private LearningItemService learningItemService;
    @Mock
    private AuthenticatedUserService authenticatedUserService;

    private VaultItemController controller;

    @BeforeEach
    void setUp() {
        controller = new VaultItemController(learningItemService, authenticatedUserService);
    }

    @Test
    void listItems_clampsPaginationBounds() {
        when(authenticatedUserService.getCurrentUserId()).thenReturn(1L);
        when(learningItemService.findItems(eq(1L), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        ResponseEntity<Page<LearningItemDTO>> res = controller.listItems(
                null, null, null, null, null, null, null, -5, 500);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(learningItemService).findItems(
                eq(1L), any(), any(), any(), any(), any(), any(), any(), pageableCaptor.capture());
        assertEquals(0, pageableCaptor.getValue().getPageNumber());
        assertEquals(100, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void createUpdateToggleAndDelete_delegateWithAuthenticatedUser() {
        LearningItemDTO item = new LearningItemDTO();
        CreateLearningItemDTO createDto = new CreateLearningItemDTO();
        UpdateLearningItemDTO updateDto = new UpdateLearningItemDTO();

        when(authenticatedUserService.getCurrentUserId()).thenReturn(4L);
        when(learningItemService.create(4L, createDto)).thenReturn(item);
        when(learningItemService.getById(4L, 10L)).thenReturn(item);
        when(learningItemService.update(4L, 10L, updateDto)).thenReturn(item);
        when(learningItemService.toggleStudy(4L, 10L, true)).thenReturn(item);

        assertEquals(HttpStatus.CREATED, controller.createItem(createDto).getStatusCode());
        assertSame(item, controller.getItem(10L).getBody());
        assertSame(item, controller.updateItem(10L, updateDto).getBody());
        assertSame(item, controller.toggleStudy(10L, Map.of("studyEnabled", true)).getBody());
        assertEquals(HttpStatus.NO_CONTENT, controller.deleteItem(10L).getStatusCode());
        verify(learningItemService).delete(4L, 10L);
    }
}
