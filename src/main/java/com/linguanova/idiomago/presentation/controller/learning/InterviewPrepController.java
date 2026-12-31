package com.linguanova.idiomago.presentation.controller.learning;

import com.linguanova.idiomago.presentation.dto.interview.*;
import com.linguanova.idiomago.service.impl.learning.InterviewPrepService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/interview")
public class InterviewPrepController {

    private final InterviewPrepService interviewPrepService;

    public InterviewPrepController(InterviewPrepService interviewPrepService) {
        this.interviewPrepService = interviewPrepService;
    }

    @GetMapping("/activities")
    public ResponseEntity<InterviewHubResponseDTO> getHub(
            @RequestParam(required = false) String roleFocus,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String activityType,
            @RequestParam(required = false) String languageCode) {
        return ResponseEntity.ok(interviewPrepService.getHub(roleFocus, category, activityType, languageCode));
    }

    @PostMapping("/activities/{slug}/complete")
    public ResponseEntity<InterviewActivityDTO> completeActivity(
            @PathVariable String slug,
            @Valid @RequestBody CompleteInterviewActivityRequestDTO request) {
        return ResponseEntity.ok(interviewPrepService.completeActivity(slug, request));
    }

    @PostMapping("/evaluate")
    public ResponseEntity<EvaluateInterviewAnswerResponseDTO> evaluateAnswer(
            @Valid @RequestBody EvaluateInterviewAnswerRequestDTO request) {
        return ResponseEntity.ok(interviewPrepService.evaluateAnswer(request));
    }
}
