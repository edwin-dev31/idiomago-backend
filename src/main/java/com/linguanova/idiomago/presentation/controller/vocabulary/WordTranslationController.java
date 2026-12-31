package com.linguanova.idiomago.presentation.controller.vocabulary;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.wordTranslation.CreateWordTranslationDTO;
import com.linguanova.idiomago.presentation.dto.wordTranslation.UpdateWordTranslationDTO;
import com.linguanova.idiomago.presentation.dto.wordTranslation.WordTranslationDTO;
import com.linguanova.idiomago.service.impl.vocabulary.WordTranslationService;
import com.linguanova.idiomago.util.exception.ErrorResponse;
import com.linguanova.idiomago.util.exception.ResourceNotFoundException;
import com.linguanova.idiomago.util.exception.UnauthorizedException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/translations")
public class WordTranslationController {

	private final WordTranslationService service;
	private final AuthenticatedUserService authenticatedUserService;

	public WordTranslationController(
			WordTranslationService service,
			AuthenticatedUserService authenticatedUserService) {
		this.service = service;
		this.authenticatedUserService = authenticatedUserService;
	}

	@GetMapping
	public List<WordTranslationDTO> getAll() {
		return service.getAll();
	}

	@GetMapping("/{id}")
	public ResponseEntity<WordTranslationDTO> getById(@PathVariable Long id) {
		return service.getById(id)
			.map(ResponseEntity::ok)
			.orElse(ResponseEntity.notFound().build());
	}

	@PostMapping
	public WordTranslationDTO save(@RequestBody CreateWordTranslationDTO createWordTranslationDTO) {
		return service.save(createWordTranslationDTO);
	}

	@PutMapping("/{id}")
	public ResponseEntity<Object> updateTranslation(@PathVariable Long id,
											   @RequestBody UpdateWordTranslationDTO dto) {
		dto.setUserId(authenticatedUserService.getCurrentUserId());
		try {
			WordTranslationDTO updated = service.update(id, dto);
			return ResponseEntity.ok(updated);
		} catch (UnauthorizedException e) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN)
					.body(new ErrorResponse(e.getMessage()));
		} catch (EntityNotFoundException | ResourceNotFoundException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(new ErrorResponse(e.getMessage()));
		}
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Object> deleteTranslation(@PathVariable Long id,
											   @RequestParam(required = false) Long userId) {
		Long currentUserId = authenticatedUserService.getCurrentUserId();
		try {
			service.delete(id, currentUserId);
			return ResponseEntity.noContent().build();
		} catch (UnauthorizedException e) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN)
					.body(new ErrorResponse(e.getMessage()));
		} catch (ResourceNotFoundException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(new ErrorResponse(e.getMessage()));
		}
	}

	@GetMapping("/language/id/{langId}")
	public List<WordTranslationDTO> getByLanguegaWordName(@PathVariable Long langId) {
		return service.getByLangId(langId);
	}
}
