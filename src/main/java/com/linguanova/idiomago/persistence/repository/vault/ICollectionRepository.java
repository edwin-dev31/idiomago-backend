package com.linguanova.idiomago.persistence.repository.vault;

import com.linguanova.idiomago.persistence.entity.vault.CollectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ICollectionRepository extends JpaRepository<CollectionEntity, Long> {

	List<CollectionEntity> findByUserIdOrderByNameAsc(Long userId);

	Optional<CollectionEntity> findByIdAndUserId(Long id, Long userId);

	boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

	List<CollectionEntity> findByIdInAndUserId(Iterable<Long> ids, Long userId);
}
