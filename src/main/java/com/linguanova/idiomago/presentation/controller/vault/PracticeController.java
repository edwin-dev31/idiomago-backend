package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.practice.PracticeQueueItemDTO;
import com.linguanova.idiomago.presentation.dto.practice.PracticeQueueResponseDTO;
import com.linguanova.idiomago.presentation.dto.practice.SubmitReviewRequestDTO;
import com.linguanova.idiomago.presentation.dto.practice.SubmitReviewResponseDTO;
import com.linguanova.idiomago.service.impl.vault.PracticeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/practice")
public class PracticeController {

	private final PracticeService practiceService;
	private final AuthenticatedUserService authenticatedUserService;

	public PracticeController(
			PracticeService practiceService,
			AuthenticatedUserService authenticatedUserService) {
		this.practiceService = practiceService;
		this.authenticatedUserService = authenticatedUserService;
	}

	@GetMapping("/queue")
	public ResponseEntity<PracticeQueueResponseDTO> getDailyQueue(
			@RequestParam(required = false) Long collectionId,
			@RequestParam(required = false) String sourceLang,
			@RequestParam(defaultValue = "20") int limit,
			@RequestParam(defaultValue = "true") boolean includeNew) {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(
				practiceService.getDailyQueue(userId, collectionId, sourceLang, limit, includeNew));
	}

	@GetMapping("/difficult")
	public ResponseEntity<List<PracticeQueueItemDTO>> getDifficultItems(
			@RequestParam(defaultValue = "15") int limit) {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(practiceService.getDifficultItems(userId, limit));
	}

	@PostMapping("/review")
	public ResponseEntity<SubmitReviewResponseDTO> submitReview(
			@Valid @RequestBody SubmitReviewRequestDTO request) {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(practiceService.submitReview(userId, request));
	}
}
