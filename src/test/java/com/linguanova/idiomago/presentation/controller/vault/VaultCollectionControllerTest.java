package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.vault.CollectionDTO;
import com.linguanova.idiomago.presentation.dto.vault.CreateCollectionDTO;
import com.linguanova.idiomago.presentation.dto.vault.UpdateCollectionDTO;
import com.linguanova.idiomago.service.impl.vault.CollectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VaultCollectionControllerTest {

    @Mock
    private CollectionService collectionService;
    @Mock
    private AuthenticatedUserService authenticatedUserService;

    private VaultCollectionController controller;

    @BeforeEach
    void setUp() {
        controller = new VaultCollectionController(collectionService, authenticatedUserService);
    }

    @Test
    void crudOperations_delegateWithAuthenticatedUser() {
        CollectionDTO dto = new CollectionDTO();
        CreateCollectionDTO createDto = new CreateCollectionDTO();
        UpdateCollectionDTO updateDto = new UpdateCollectionDTO();

        when(authenticatedUserService.getCurrentUserId()).thenReturn(2L);
        when(collectionService.listByUser(2L)).thenReturn(List.of(dto));
        when(collectionService.create(2L, createDto)).thenReturn(dto);
        when(collectionService.update(2L, 8L, updateDto)).thenReturn(dto);

        assertEquals(1, controller.listCollections().getBody().size());
        assertEquals(HttpStatus.CREATED, controller.createCollection(createDto).getStatusCode());
        assertSame(dto, controller.updateCollection(8L, updateDto).getBody());
        assertEquals(HttpStatus.NO_CONTENT, controller.deleteCollection(8L).getStatusCode());
        verify(collectionService).delete(2L, 8L);
    }
}
