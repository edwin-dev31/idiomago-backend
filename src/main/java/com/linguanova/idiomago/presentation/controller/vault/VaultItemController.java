package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.vault.BatchImportResultDTO;
import com.linguanova.idiomago.presentation.dto.vault.CreateLearningItemDTO;
import com.linguanova.idiomago.presentation.dto.vault.LearningItemDTO;
import com.linguanova.idiomago.presentation.dto.vault.UpdateLearningItemDTO;
import com.linguanova.idiomago.service.impl.vault.LearningItemService;
import com.linguanova.idiomago.service.impl.vault.VaultBatchImportService;
import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vault/items")
public class VaultItemController {

	private final LearningItemService learningItemService;
	private final VaultBatchImportService batchImportService;
	private final AuthenticatedUserService authenticatedUserService;

	public VaultItemController(
			LearningItemService learningItemService,
			VaultBatchImportService batchImportService,
			AuthenticatedUserService authenticatedUserService) {
		this.learningItemService = learningItemService;
		this.batchImportService = batchImportService;
		this.authenticatedUserService = authenticatedUserService;
	}

	@GetMapping
	public ResponseEntity<Page<LearningItemDTO>> listItems(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String sourceLang,
			@RequestParam(required = false) String targetLang,
			@RequestParam(required = false) Long collectionId,
			@RequestParam(required = false) LearningItemType itemType,
			@RequestParam(required = false) MasteryStatus masteryStatus,
			@RequestParam(required = false) Boolean studyEnabled,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {

		Long userId = authenticatedUserService.getCurrentUserId();
		int safeSize = Math.min(Math.max(size, 1), 100);
		int safePage = Math.max(page, 0);
		Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

		Page<LearningItemDTO> result = learningItemService.findItems(
				userId, q, sourceLang, targetLang, collectionId, itemType, masteryStatus, studyEnabled, pageable);
		return ResponseEntity.ok(result);
	}

	@GetMapping("/{id}")
	public ResponseEntity<LearningItemDTO> getItem(@PathVariable Long id) {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(learningItemService.getById(userId, id));
	}

	@PostMapping
	public ResponseEntity<LearningItemDTO> createItem(@Valid @RequestBody CreateLearningItemDTO dto) {
		Long userId = authenticatedUserService.getCurrentUserId();
		LearningItemDTO created = learningItemService.create(userId, dto);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<BatchImportResultDTO> importItems(
			@RequestParam("file") MultipartFile file,
			@RequestParam(defaultValue = "en") String defaultSourceLanguageCode,
			@RequestParam(defaultValue = "es") String defaultTargetLanguageCode,
			@RequestParam(defaultValue = "true") boolean studyEnabled,
			@RequestParam(defaultValue = "true") boolean skipDuplicates,
			@RequestParam(required = false) List<Long> collectionIds) {
		Long userId = authenticatedUserService.getCurrentUserId();
		BatchImportResultDTO result = batchImportService.importFile(
				userId,
				file,
				defaultSourceLanguageCode,
				defaultTargetLanguageCode,
				studyEnabled,
				skipDuplicates,
				collectionIds
		);
		return ResponseEntity.status(HttpStatus.CREATED).body(result);
	}

	@GetMapping("/import/template")
	public ResponseEntity<byte[]> downloadImportTemplate() {
		byte[] data = batchImportService.generateExcelTemplate();
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.parseMediaType(
				"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
		headers.setContentDisposition(ContentDisposition.attachment().filename("idiomago-vault-template.xlsx").build());
		return ResponseEntity.ok().headers(headers).body(data);
	}

	@PutMapping("/{id}")
	public ResponseEntity<LearningItemDTO> updateItem(
			@PathVariable Long id,
			@Valid @RequestBody UpdateLearningItemDTO dto) {
		Long userId = authenticatedUserService.getCurrentUserId();
		return ResponseEntity.ok(learningItemService.update(userId, id, dto));
	}

	@PatchMapping("/{id}/study")
	public ResponseEntity<LearningItemDTO> toggleStudy(
			@PathVariable Long id,
			@RequestBody Map<String, Boolean> body) {
		Long userId = authenticatedUserService.getCurrentUserId();
		boolean enabled = Boolean.TRUE.equals(body.get("studyEnabled"));
		return ResponseEntity.ok(learningItemService.toggleStudy(userId, id, enabled));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteItem(@PathVariable Long id) {
		Long userId = authenticatedUserService.getCurrentUserId();
		learningItemService.delete(userId, id);
		return ResponseEntity.noContent().build();
	}
}
