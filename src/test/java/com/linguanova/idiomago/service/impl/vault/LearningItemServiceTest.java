package com.linguanova.idiomago.service.impl.vault;

import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import com.linguanova.idiomago.persistence.entity.vault.LearningItemEntity;
import com.linguanova.idiomago.persistence.entity.auth.UserEntity;
import com.linguanova.idiomago.persistence.repository.vault.ICollectionRepository;
import com.linguanova.idiomago.persistence.repository.vault.ILearningItemRepository;
import com.linguanova.idiomago.persistence.repository.auth.IUserRepository;
import com.linguanova.idiomago.presentation.dto.vault.CreateLearningItemDTO;
import com.linguanova.idiomago.presentation.dto.vault.LearningItemDTO;
import com.linguanova.idiomago.presentation.dto.vault.UpdateLearningItemDTO;
import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LearningItemServiceTest {

	@Mock
	private ILearningItemRepository itemRepository;
	@Mock
	private ICollectionRepository collectionRepository;
	@Mock
	private IUserRepository userRepository;

	private LearningItemService service;

	@BeforeEach
	void setUp() {
		service = new LearningItemService(itemRepository, collectionRepository, userRepository);
	}

	@Test
	void create_validItemWithCollections_initializesSrsDefaultsAndLinksCollections() {
		UserEntity user = new UserEntity();
		user.setId(1L);

		CollectionEntity col = new CollectionEntity();
		col.setId(10L);
		col.setName("Interviews");
		col.setColor("#0ea5e9");

		CreateLearningItemDTO dto = new CreateLearningItemDTO();
		dto.setItemType(LearningItemType.EXPRESSION);
		dto.setSourceLanguageCode("EN");
		dto.setTargetLanguageCode("ES");
		dto.setSourceText("  look forward to  ");
		dto.setTranslatedText("  tener ganas de  ");
		dto.setContextSentence("I look forward to meeting you.");
		dto.setStudyEnabled(true);
		dto.setCollectionIds(List.of(10L));

		when(userRepository.findById(1L)).thenReturn(Optional.of(user));
		when(collectionRepository.findByIdInAndUserId(List.of(10L), 1L)).thenReturn(List.of(col));
		when(itemRepository.save(any(LearningItemEntity.class))).thenAnswer(inv -> {
			LearningItemEntity saved = inv.getArgument(0);
			saved.setId(50L);
			return saved;
		});

		LearningItemDTO result = service.create(1L, dto);

		assertEquals(50L, result.getId());
		assertEquals(LearningItemType.EXPRESSION, result.getItemType());
		assertEquals("en", result.getSourceLanguageCode());
		assertEquals("es", result.getTargetLanguageCode());
		assertEquals("look forward to", result.getSourceText());
		assertEquals("tener ganas de", result.getTranslatedText());
		assertEquals(MasteryStatus.NEW, result.getMasteryStatus());
		assertEquals(2.5, result.getEaseFactor());
		assertEquals(0, result.getIntervalDays());
		assertNotNull(result.getNextReviewAt());
		assertEquals(1, result.getCollections().size());
		assertEquals("Interviews", result.getCollections().get(0).getName());
	}

	@Test
	void getById_otherUsersItem_throwsResourceNotFound() {
		when(itemRepository.findByIdAndUserId(99L, 2L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.getById(2L, 99L));
	}

	@Test
	void update_ownerItem_updatesFieldsAndStudyState() {
		LearningItemEntity existing = new LearningItemEntity();
		existing.setId(12L);
		existing.setSourceLanguageCode("en");
		existing.setTargetLanguageCode("es");
		existing.setSourceText("old");
		existing.setTranslatedText("viejo");
		existing.setStudyEnabled(false);

		UpdateLearningItemDTO dto = new UpdateLearningItemDTO();
		dto.setSourceText("updated");
		dto.setTranslatedText("actualizado");
		dto.setPersonalNote("remember this");
		dto.setStudyEnabled(true);

		when(itemRepository.findByIdAndUserId(12L, 1L)).thenReturn(Optional.of(existing));
		when(itemRepository.save(existing)).thenReturn(existing);

		LearningItemDTO result = service.update(1L, 12L, dto);

		assertEquals("updated", result.getSourceText());
		assertEquals("actualizado", result.getTranslatedText());
		assertEquals("remember this", result.getPersonalNote());
		assertTrue(result.getStudyEnabled());
		assertNotNull(result.getNextReviewAt());
	}

	@Test
	void delete_ownerItem_deletesEntity() {
		LearningItemEntity existing = new LearningItemEntity();
		existing.setId(12L);

		when(itemRepository.findByIdAndUserId(12L, 1L)).thenReturn(Optional.of(existing));

		service.delete(1L, 12L);

		verify(itemRepository).delete(existing);
	}
}
