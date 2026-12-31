package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.vault.CollectionDTO;
import com.linguanova.idiomago.presentation.dto.vault.CreateCollectionDTO;
import com.linguanova.idiomago.presentation.dto.vault.UpdateCollectionDTO;
import com.linguanova.idiomago.service.impl.vault.CollectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vault/collections")
public class VaultCollectionController {

	private final CollectionService collectionService;
	private final AuthenticatedUserService authenticatedUserService;

	public VaultCollectionController(
			CollectionService collectionService,
			AuthenticatedUserService authenticatedUserService) {
		this.collectionService = collectionService;
		this.authenticatedUserService = authenticatedUserService;
	}

	@GetMapping
	public ResponseEntity<List<CollectionDTO>> listCollections() {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(collectionService.listByUser(userId));
	}

	@PostMapping
	public ResponseEntity<CollectionDTO> createCollection(@Valid @RequestBody CreateCollectionDTO dto) {
		Long userId = authenticatedUserService.getCurrentUserId();
		CollectionDTO created = collectionService.create(userId, dto);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@PutMapping("/{id}")
	public ResponseEntity<CollectionDTO> updateCollection(
			@PathVariable Long id,
			@Valid @RequestBody UpdateCollectionDTO dto) {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(collectionService.update(userId, id, dto));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteCollection(@PathVariable Long id) {
		Long userId = authenticatedUserService.getCurrentUserId();
		collectionService.delete(userId, id);
		return ResponseEntity.noContent().build();
	}
}
