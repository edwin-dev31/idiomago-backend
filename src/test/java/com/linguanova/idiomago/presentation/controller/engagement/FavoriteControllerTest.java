package com.linguanova.idiomago.presentation.controller.engagement;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.favorite.CreateFavoriteDTO;
import com.linguanova.idiomago.presentation.dto.favorite.FavoriteDTO;
import com.linguanova.idiomago.service.impl.engagement.FavoriteService;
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
class FavoriteControllerTest {

    @Mock
    private FavoriteService service;
    @Mock
    private AuthenticatedUserService authenticatedUserService;

    private FavoriteController controller;

    @BeforeEach
    void setUp() {
        controller = new FavoriteController(service, authenticatedUserService);
    }

    @Test
    void create_overwritesUserIdWithAuthenticatedUser() {
        CreateFavoriteDTO dto = new CreateFavoriteDTO();
        dto.setUserId(999L);
        dto.setWordTranslationId(10L);
        FavoriteDTO saved = new FavoriteDTO();

        when(authenticatedUserService.getCurrentUserId()).thenReturn(7L);
        when(service.save(dto)).thenReturn(saved);

        var res = controller.create(dto);

        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertEquals(7L, dto.getUserId());
        assertSame(saved, res.getBody());
    }

    @Test
    void getAllGetByUserAndDelete_enforceAuthentication() {
        FavoriteDTO fav = new FavoriteDTO();
        when(authenticatedUserService.getCurrentUserId()).thenReturn(7L);
        when(service.getByUserId(7L)).thenReturn(List.of(fav));

        assertEquals(1, controller.getAll().getBody().size());
        assertEquals(1, controller.getByUserId(7L).getBody().size());
        assertEquals(HttpStatus.NO_CONTENT, controller.delete(7L, 10L).getStatusCode());

        verify(authenticatedUserService, times(2)).requireSameUser(7L);
        verify(service).delete(7L, 10L);
    }
}
