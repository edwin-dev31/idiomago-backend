package com.linguanova.idiomago.presentation.controller.learning;

import com.linguanova.idiomago.presentation.dto.explore.*;
import com.linguanova.idiomago.service.impl.learning.LearningExploreService;
import com.linguanova.idiomago.util.enums.ExpressionType;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/explore")
public class LearningExploreController {

    private final LearningExploreService exploreService;

    public LearningExploreController(LearningExploreService exploreService) {
        this.exploreService = exploreService;
    }

    @GetMapping("/situations")
    public ResponseEntity<List<LearningSituationDTO>> listSituations() {
        return ResponseEntity.ok(exploreService.listSituations());
    }

    @PostMapping("/situations")
    public ResponseEntity<LearningSituationDTO> createSituation(@Valid @RequestBody CreateLearningSituationDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exploreService.createSituation(dto));
    }

    @PatchMapping("/situations/{id}")
    public ResponseEntity<LearningSituationDTO> patchSituation(
            @PathVariable Long id,
            @Valid @RequestBody PatchLearningSituationDTO dto) {
        return ResponseEntity.ok(exploreService.patchSituation(id, dto));
    }

    @GetMapping("/expressions")
    public ResponseEntity<Page<LearningExpressionDTO>> searchExpressions(
            @RequestParam(required = false) String situation,
            @RequestParam(required = false) ExpressionType type,
            @RequestParam(required = false) String baseVerb,
            @RequestParam(required = false) String languageCode,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size) {
        return ResponseEntity.ok(
                exploreService.searchExpressions(situation, type, baseVerb, languageCode, q, page, size)
        );
    }

    @GetMapping("/base-verbs")
    public ResponseEntity<List<String>> listBaseVerbs() {
        return ResponseEntity.ok(exploreService.listBaseVerbs());
    }

    @PostMapping("/expressions")
    public ResponseEntity<LearningExpressionDTO> createExpression(
            @Valid @RequestBody CreateLearningExpressionDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exploreService.createExpression(dto));
    }

    @PatchMapping("/expressions/{id}")
    public ResponseEntity<LearningExpressionDTO> patchExpression(
            @PathVariable Long id,
            @Valid @RequestBody PatchLearningExpressionDTO dto) {
        return ResponseEntity.ok(exploreService.patchExpression(id, dto));
    }
}
