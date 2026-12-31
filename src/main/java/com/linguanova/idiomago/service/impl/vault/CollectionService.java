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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CollectionService {

	private final ICollectionRepository collectionRepository;
	private final ILearningItemRepository itemRepository;
	private final IUserRepository userRepository;

	public CollectionService(
			ICollectionRepository collectionRepository,
			ILearningItemRepository itemRepository,
			IUserRepository userRepository) {
		this.collectionRepository = collectionRepository;
		this.itemRepository = itemRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public List<CollectionDTO> listByUser(Long userId) {
		LocalDateTime now = LocalDateTime.now();
		return collectionRepository.findByUserIdOrderByNameAsc(userId).stream()
				.map(collection -> toDTO(collection, userId, now))
				.toList();
	}

	@Transactional
	public CollectionDTO create(Long userId, CreateCollectionDTO dto) {
		String trimmedName = dto.getName().trim();
		if (collectionRepository.existsByUserIdAndNameIgnoreCase(userId, trimmedName)) {
			throw new DuplicateResourceException("A collection with name '" + trimmedName + "' already exists.");
		}

		UserEntity user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

		CollectionEntity entity = new CollectionEntity();
		entity.setUser(user);
		entity.setName(trimmedName);
		entity.setDescription(trimToNull(dto.getDescription()));
		entity.setColor(trimToNull(dto.getColor()));
		entity.setIcon(trimToNull(dto.getIcon()));

		CollectionEntity saved = collectionRepository.save(entity);
		return toDTO(saved, userId, LocalDateTime.now());
	}

	@Transactional
	public CollectionDTO update(Long userId, Long collectionId, UpdateCollectionDTO dto) {
		CollectionEntity entity = collectionRepository.findByIdAndUserId(collectionId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Collection not found: " + collectionId));

		String trimmedName = dto.getName().trim();
		if (!entity.getName().equalsIgnoreCase(trimmedName)
				&& collectionRepository.existsByUserIdAndNameIgnoreCase(userId, trimmedName)) {
			throw new DuplicateResourceException("A collection with name '" + trimmedName + "' already exists.");
		}

		entity.setName(trimmedName);
		entity.setDescription(trimToNull(dto.getDescription()));
		entity.setColor(trimToNull(dto.getColor()));
		entity.setIcon(trimToNull(dto.getIcon()));

		CollectionEntity updated = collectionRepository.save(entity);
		return toDTO(updated, userId, LocalDateTime.now());
	}

	@Transactional
	public void delete(Long userId, Long collectionId) {
		CollectionEntity entity = collectionRepository.findByIdAndUserId(collectionId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Collection not found: " + collectionId));

		// Unlink items so deleting a collection never deletes the learning items themselves
		for (LearningItemEntity item : entity.getItems()) {
			item.getCollections().remove(entity);
		}
		entity.getItems().clear();

		collectionRepository.delete(entity);
	}

	private CollectionDTO toDTO(CollectionEntity entity, Long userId, LocalDateTime now) {
		CollectionDTO dto = new CollectionDTO();
		dto.setId(entity.getId());
		dto.setName(entity.getName());
		dto.setDescription(entity.getDescription());
		dto.setColor(entity.getColor());
		dto.setIcon(entity.getIcon());
		dto.setCreatedAt(entity.getCreatedAt());
		if (entity.getId() != null) {
			dto.setItemCount(itemRepository.countByCollectionIdAndUserId(entity.getId(), userId));
			dto.setDueCount(itemRepository.countDueByCollectionIdAndUserId(entity.getId(), userId, now));
		}
		return dto;
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
