package com.linguanova.idiomago.presentation.controller;

import com.linguanova.idiomago.config.security.AuthenticatedUserService;
import com.linguanova.idiomago.presentation.dto.reaction.CreateReactionDTO;
import com.linguanova.idiomago.presentation.dto.reaction.ReactionDTO;
import com.linguanova.idiomago.service.impl.ReactionService;
import com.linguanova.idiomago.util.exception.ErrorResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reactions")
@RequiredArgsConstructor
public class ReactionController {

    private final ReactionService service;
    private final AuthenticatedUserService authenticatedUserService;

    @PostMapping
    public ReactionDTO create(@RequestBody CreateReactionDTO dto) {
        dto.setUserId(authenticatedUserService.getCurrentUserId());
        return service.create(dto);
    }

    @GetMapping
    public List<ReactionDTO> getAll() {
        return service.getAll();
    }

    @GetMapping("/word/{wordId}")
    public ResponseEntity<Object> getByWordTranslation(@PathVariable Long wordId) {
        List<ReactionDTO> reactions = service.getByWordTranslationId(wordId);
        if (reactions.isEmpty()) {
            return ResponseEntity.status(404).body(new ErrorResponse("No reactions were found for the word"));
        }
        return ResponseEntity.ok(reactions);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> delete(@PathVariable Long id) {
        Long currentUserId = authenticatedUserService.getCurrentUserId();
        boolean deleted = service.delete(id, currentUserId);
        if (deleted) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.status(404).body(new ErrorResponse("Reaction not found"));
        }
    }
}
