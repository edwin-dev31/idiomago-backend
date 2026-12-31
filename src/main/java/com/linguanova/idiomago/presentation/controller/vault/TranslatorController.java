package com.linguanova.idiomago.presentation.controller.vault;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.external.words.OpenAIService;
import com.linguanova.idiomago.presentation.dto.translator.RefineTranslationRequestDTO;
import com.linguanova.idiomago.presentation.dto.translator.RefineTranslationResponseDTO;
import com.linguanova.idiomago.presentation.dto.translator.TranslateRequestDTO;
import com.linguanova.idiomago.presentation.dto.translator.TranslateResponseDTO;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/translator")
public class TranslatorController {

    private final OpenAIService openAIService;
    private final AuthenticatedUserService authenticatedUserService;

    public TranslatorController(OpenAIService openAIService, AuthenticatedUserService authenticatedUserService) {
        this.openAIService = openAIService;
        this.authenticatedUserService = authenticatedUserService;
    }

    @PostMapping("/translate")
    public ResponseEntity<TranslateResponseDTO> translateBase(
            @Valid @RequestBody TranslateRequestDTO request) {
        authenticatedUserService.getCurrentUserId();
        TranslateResponseDTO response = openAIService.translateBase(
                request.text(),
                request.sourceLang(),
                request.targetLang()
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refine")
    public ResponseEntity<RefineTranslationResponseDTO> refineTranslation(
            @Valid @RequestBody RefineTranslationRequestDTO request) {
        authenticatedUserService.getCurrentUserId();
        RefineTranslationResponseDTO response = openAIService.refineContextualTranslation(
                request.text(),
                request.sourceLang(),
                request.targetLang(),
                request.draftTranslation()
        );
        return ResponseEntity.ok(response);
    }
}
