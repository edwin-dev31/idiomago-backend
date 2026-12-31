package com.linguanova.idiomago.presentation.controller.learning;

import com.linguanova.idiomago.presentation.dto.scenes.LearningSceneDTO;
import com.linguanova.idiomago.service.impl.learning.LearningSceneService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scenes")
public class LearningSceneController {

    private final LearningSceneService sceneService;

    public LearningSceneController(LearningSceneService sceneService) {
        this.sceneService = sceneService;
    }

    @GetMapping
    public ResponseEntity<List<LearningSceneDTO>> listScenes(
            @RequestParam(required = false) String situation,
            @RequestParam(required = false) String level) {
        return ResponseEntity.ok(sceneService.listScenes(situation, level));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<LearningSceneDTO> getScene(@PathVariable String slug) {
        return ResponseEntity.ok(sceneService.getSceneBySlug(slug));
    }
}
