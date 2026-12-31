package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.vault.ICollectionRepository;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.vault.CollectionDTO;
import com.linguanova.idiomago.presentation.dto.vault.CreateCollectionDTO;
import com.linguanova.idiomago.presentation.dto.vault.UpdateCollectionDTO;
import com.linguanova.idiomago.util.exception.DuplicateResourceException;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CollectionServiceTest {

	@Mock
	private ICollectionRepository collectionRepository;
	@Mock
	private ILearningItemRepository itemRepository;
	@Mock
	private IUserRepository userRepository;

	private CollectionService service;

	@BeforeEach
	void setUp() {
		service = new CollectionService(collectionRepository, itemRepository, userRepository);
	}

	@Test
	void create_duplicateNameForUser_throwsDuplicateResource() {
		CreateCollectionDTO dto = new CreateCollectionDTO();
		dto.setName("Travel");

		when(collectionRepository.existsByUserIdAndNameIgnoreCase(1L, "Travel")).thenReturn(true);

		assertThrows(DuplicateResourceException.class, () -> service.create(1L, dto));
		verify(collectionRepository, never()).save(any());
	}

	@Test
	void create_validCollection_savesAndReturnsDto() {
		UserEntity user = new UserEntity();
		user.setId(1L);

		CreateCollectionDTO dto = new CreateCollectionDTO();
		dto.setName("  Travel  ");
		dto.setDescription("Useful phrases");
		dto.setColor("#0ea5e9");

		when(collectionRepository.existsByUserIdAndNameIgnoreCase(1L, "Travel")).thenReturn(false);
		when(userRepository.findById(1L)).thenReturn(Optional.of(user));
		when(collectionRepository.save(any(CollectionEntity.class))).thenAnswer(inv -> {
			CollectionEntity saved = inv.getArgument(0);
			saved.setId(5L);
			return saved;
		});
		when(itemRepository.countByCollectionIdAndUserId(5L, 1L)).thenReturn(0L);
		when(itemRepository.countDueByCollectionIdAndUserId(eq(5L), eq(1L), any())).thenReturn(0L);

		CollectionDTO result = service.create(1L, dto);

		assertEquals(5L, result.getId());
		assertEquals("Travel", result.getName());
		assertEquals("Useful phrases", result.getDescription());
		assertEquals("#0ea5e9", result.getColor());
	}

	@Test
	void update_notOwnedCollection_throwsResourceNotFound() {
		UpdateCollectionDTO dto = new UpdateCollectionDTO();
		dto.setName("Renamed");

		when(collectionRepository.findByIdAndUserId(5L, 2L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.update(2L, 5L, dto));
	}

	@Test
	void delete_unlinksItemsAndDeletesCollection() {
		CollectionEntity collection = new CollectionEntity();
		collection.setId(5L);
		collection.setName("Travel");

		LearningItemEntity item = new LearningItemEntity();
		item.setId(100L);
		item.getCollections().add(collection);
		collection.getItems().add(item);

		when(collectionRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(collection));

		service.delete(1L, 5L);

		assertFalse(item.getCollections().contains(collection));
		assertTrue(collection.getItems().isEmpty());
		verify(collectionRepository).delete(collection);
	}
}
