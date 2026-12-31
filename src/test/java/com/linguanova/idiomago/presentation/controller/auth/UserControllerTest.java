package com.linguanova.idiomago.presentation.controller.auth;

import com.linguanova.idiomago.service.impl.auth.UserService;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.external.cloudinary.CloudinaryResponse;
import com.linguanova.idiomago.external.cloudinary.CloudinaryService;
import com.linguanova.idiomago.presentation.dto.user.UserDTO;
import com.linguanova.idiomago.presentation.dto.user.UserUpdateDTO;
import com.linguanova.idiomago.service.interfaces.IUserService;
import com.linguanova.idiomago.util.mapper.impl.user.UpdateUserMapper;
import com.linguanova.idiomago.util.mapper.interfaces.user.IUpdateUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private IUserService userService;
    @Mock
    private CloudinaryService cloudinaryService;
    @Mock
    private IUpdateUserMapper iUpdateUserMapper;
    @Mock
    private AuthenticatedUserService authenticatedUserService;

    private UserController controller;

    @BeforeEach
    void setUp() {
        UpdateUserMapper updateUserMapper = new UpdateUserMapper();
        updateUserMapper.mapper = iUpdateUserMapper;
        controller = new UserController(userService, cloudinaryService, updateUserMapper, authenticatedUserService);
    }

    @Test
    void getCurrentUserAndGetById_returnUserOr404() {
        UserDTO user = new UserDTO();
        when(authenticatedUserService.getCurrentUserId()).thenReturn(1L);
        when(userService.findById(1L)).thenReturn(Optional.of(user));
        when(userService.findById(2L)).thenReturn(Optional.empty());

        assertEquals(HttpStatus.OK, controller.getCurrentUser().getStatusCode());
        assertEquals(HttpStatus.OK, controller.getById(1L).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, controller.getById(2L).getStatusCode());
        verify(authenticatedUserService).requireSameUser(1L);
        verify(authenticatedUserService).requireSameUser(2L);
    }

    @Test
    void updateAndDelete_enforceSameUser() {
        UserUpdateDTO updateDto = new UserUpdateDTO();
        UserDTO updated = new UserDTO();
        when(userService.update(1L, updateDto)).thenReturn(updated);

        assertSame(updated, controller.update(1L, updateDto).getBody());
        assertEquals(HttpStatus.NO_CONTENT, controller.delete(1L).getStatusCode());
        verify(authenticatedUserService, times(2)).requireSameUser(1L);
        verify(userService).delete(1L);
    }

    @Test
    void uploadAvatar_deletesOldImageAndUploadsNewOne() throws Exception {
        UserDTO existing = new UserDTO();
        existing.setImagePublicId("avatars/old");
        UserUpdateDTO mappedUpdate = new UserUpdateDTO();
        UserDTO updated = new UserDTO();
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", "x".getBytes());

        when(userService.findById(1L)).thenReturn(Optional.of(existing));
        when(cloudinaryService.upload(file)).thenReturn(new CloudinaryResponse("https://cdn/new.png", "avatars/new"));
        when(iUpdateUserMapper.mapToUpdate(existing)).thenReturn(mappedUpdate);
        when(userService.update(1L, mappedUpdate)).thenReturn(updated);

        ResponseEntity<Object> res = controller.uploadAvatar(1L, file);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertSame(updated, res.getBody());
        verify(cloudinaryService).delete("avatars/old");
    }

    @Test
    void uploadAvatar_returns400OnIOException() throws Exception {
        UserDTO existing = new UserDTO();
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", "x".getBytes());
        when(userService.findById(1L)).thenReturn(Optional.of(existing));
        when(cloudinaryService.upload(file)).thenThrow(new IOException("corrupt"));

        ResponseEntity<Object> res = controller.uploadAvatar(1L, file);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }
}
