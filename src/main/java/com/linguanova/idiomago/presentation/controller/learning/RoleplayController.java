package com.linguanova.idiomago.presentation.controller.learning;

import com.linguanova.idiomago.external.words.OpenAIService;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayRequestDTO;
import com.linguanova.idiomago.presentation.dto.roleplay.RoleplayResponseDTO;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/roleplay")
public class RoleplayController {

    private final OpenAIService openAIService;

    public RoleplayController(OpenAIService openAIService) {
        this.openAIService = openAIService;
    }

    @PostMapping("/reply")
    public ResponseEntity<RoleplayResponseDTO> reply(@Valid @RequestBody RoleplayRequestDTO request) {
        return ResponseEntity.ok(openAIService.generateRoleplayReply(request));
    }
}
