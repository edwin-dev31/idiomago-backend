package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.progress.DailyActivityDTO;
import com.linguanova.idiomago.presentation.dto.progress.ProgressSummaryDTO;
import com.linguanova.idiomago.presentation.dto.progress.UpdateDailyGoalDTO;
import com.linguanova.idiomago.service.impl.vault.ProgressService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

	private final ProgressService progressService;
	private final AuthenticatedUserService authenticatedUserService;

	public ProgressController(
			ProgressService progressService,
			AuthenticatedUserService authenticatedUserService) {
		this.progressService = progressService;
		this.authenticatedUserService = authenticatedUserService;
	}

	@GetMapping("/summary")
	public ResponseEntity<ProgressSummaryDTO> getSummary() {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(progressService.getSummary(userId));
	}

	@GetMapping("/history")
	public ResponseEntity<List<DailyActivityDTO>> getHistory(
			@RequestParam(defaultValue = "30") int days) {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(progressService.getHistory(userId, days));
	}

	@PutMapping("/goal")
	public ResponseEntity<Map<String, Integer>> updateDailyGoal(
			@Valid @RequestBody UpdateDailyGoalDTO dto) {
		Long userId = authenticatedUserService.getCurrentUserId();
		int updated = progressService.updateDailyGoal(userId, dto.getDailyGoal());
		return ResponseEntity.ok(Map.of("dailyGoal", updated));
	}
}
