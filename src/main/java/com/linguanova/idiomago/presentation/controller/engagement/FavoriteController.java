package com.linguanova.idiomago.presentation.controller.engagement;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.favorite.CreateFavoriteDTO;
import com.linguanova.idiomago.presentation.dto.favorite.FavoriteDTO;
import com.linguanova.idiomago.service.impl.engagement.FavoriteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

	private final FavoriteService service;
	private final AuthenticatedUserService authenticatedUserService;

	public FavoriteController(
			FavoriteService service,
			AuthenticatedUserService authenticatedUserService) {
		this.service = service;
		this.authenticatedUserService = authenticatedUserService;
	}

	@PostMapping
	public ResponseEntity<FavoriteDTO> create(@RequestBody CreateFavoriteDTO dto) {
		dto.setUserId(authenticatedUserService.getCurrentUserId());
		return ResponseEntity.status(HttpStatus.CREATED).body(service.save(dto));
	}

	@DeleteMapping("/{userId}/{wordTranslationId}")
	public ResponseEntity<Void> delete(@PathVariable Long userId, @PathVariable Long wordTranslationId) {
		authenticatedUserService.requireSameUser(userId);
		service.delete(userId, wordTranslationId);
		return ResponseEntity.noContent().build();
	}

	@GetMapping
	public ResponseEntity<List<FavoriteDTO>> getAll() {
		return ResponseEntity.ok(service.getByUserId(authenticatedUserService.getCurrentUserId()));
	}

	@GetMapping("/{userId}")
	public ResponseEntity<List<FavoriteDTO>> getByUserId(@PathVariable Long userId) {
		authenticatedUserService.requireSameUser(userId);
		return ResponseEntity.ok(service.getByUserId(userId));
	}
}
