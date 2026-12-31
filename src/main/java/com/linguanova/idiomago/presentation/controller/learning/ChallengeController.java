package com.linguanova.idiomago.presentation.controller.learning;

import com.linguanova.idiomago.presentation.dto.challenge.ChallengeProgressDTO;
import com.linguanova.idiomago.service.impl.learning.ChallengeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/challenges")
public class ChallengeController {

    private final ChallengeService challengeService;

    public ChallengeController(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    @GetMapping
    public ResponseEntity<List<ChallengeProgressDTO>> listMyChallenges() {
        return ResponseEntity.ok(challengeService.listMyChallenges());
    }

    @PostMapping("/{slug}/increment")
    public ResponseEntity<ChallengeProgressDTO> incrementChallenge(
            @PathVariable String slug,
            @RequestParam(defaultValue = "1") int amount) {
        return ResponseEntity.ok(challengeService.incrementChallenge(slug, amount));
    }
}
