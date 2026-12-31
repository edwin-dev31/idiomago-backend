package com.linguanova.idiomago.service.impl.auth;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.user.CreateUserDTO;
import com.linguanova.idiomago.presentation.dto.user.UserDTO;
import com.linguanova.idiomago.presentation.dto.user.UserUpdateDTO;
import com.linguanova.idiomago.util.exception.DuplicateResourceException;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import com.linguanova.idiomago.util.mapper.impl.user.CreateUserMapper;
import com.linguanova.idiomago.util.mapper.impl.user.UpdateUserMapper;
import com.linguanova.idiomago.util.mapper.impl.user.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private IUserRepository repository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private CreateUserMapper createUserMapper;
    @Mock
    private UpdateUserMapper updateUserMapper;
    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(repository, userMapper, createUserMapper, updateUserMapper, passwordEncoder);
    }

    @Test
    void save_encodesPasswordAndPersistsUser() {
        CreateUserDTO dto = new CreateUserDTO();
        dto.setEmail("new@example.com");
        dto.setPassword("plain123");

        UserEntity entity = new UserEntity();
        UserDTO expected = new UserDTO();

        when(createUserMapper.mapFrom(dto)).thenReturn(entity);
        when(repository.findByEmail("new@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("plain123")).thenReturn("$2a$10$encodedHash");
        when(repository.save(entity)).thenReturn(entity);
        when(userMapper.mapTo(entity)).thenReturn(expected);

        UserDTO result = service.save(dto);

        assertSame(expected, result);
        assertEquals("$2a$10$encodedHash", entity.getPassword());
    }

    @Test
    void save_throwsWhenEmailAlreadyExists() {
        CreateUserDTO dto = new CreateUserDTO();
        dto.setEmail("dup@example.com");
        when(createUserMapper.mapFrom(dto)).thenReturn(new UserEntity());
        when(repository.findByEmail("dup@example.com")).thenReturn(Optional.of(new UserEntity()));

        assertThrows(DuplicateResourceException.class, () -> service.save(dto));
        verify(repository, never()).save(any());
    }

    @Test
    void update_updatesProvidedFieldsAndEncodesRawPassword() {
        UserEntity existing = new UserEntity();
        existing.setUsername("old");
        existing.setEmail("old@example.com");

        UserUpdateDTO updateDto = new UserUpdateDTO();
        updateDto.setUsername("newname");
        updateDto.setPassword("newSecret");
        updateDto.setVerified(true);

        UserDTO expected = new UserDTO();
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(passwordEncoder.encode("newSecret")).thenReturn("$2a$10$newHash");
        when(repository.save(existing)).thenReturn(existing);
        when(userMapper.mapTo(existing)).thenReturn(expected);

        UserDTO result = service.update(1L, updateDto);

        assertSame(expected, result);
        assertEquals("newname", existing.getUsername());
        assertEquals("old@example.com", existing.getEmail());
        assertEquals("$2a$10$newHash", existing.getPassword());
        assertTrue(existing.getVerified());
    }

    @Test
    void update_doesNotReencodeAlreadyBcryptPassword() {
        String bcryptHash = "$2a$10$12345678901234567890123456789012345678901234567890123";
        UserEntity existing = new UserEntity();
        UserUpdateDTO updateDto = new UserUpdateDTO();
        updateDto.setPassword(bcryptHash);

        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);
        when(userMapper.mapTo(existing)).thenReturn(new UserDTO());

        service.update(1L, updateDto);

        assertEquals(bcryptHash, existing.getPassword());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void update_throwsWhenUserNotFound() {
        when(repository.findById(77L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.update(77L, new UserUpdateDTO()));
    }

    @Test
    void findAllFindByIdAndDelete_delegateToRepository() {
        UserEntity entity = new UserEntity();
        UserDTO dto = new UserDTO();
        when(repository.findAll()).thenReturn(List.of(entity));
        when(userMapper.mapToList(List.of(entity))).thenReturn(List.of(dto));
        when(repository.findById(2L)).thenReturn(Optional.of(entity));
        when(userMapper.mapTo(entity)).thenReturn(dto);

        assertEquals(1, service.findAll().size());
        assertTrue(service.findById(2L).isPresent());

        service.delete(2L);
        verify(repository).deleteById(2L);
    }
}
