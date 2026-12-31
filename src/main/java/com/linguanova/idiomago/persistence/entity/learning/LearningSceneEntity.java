package com.linguanova.idiomago.persistence.entity.learning;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "learning_scene")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningSceneEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "situation_id", nullable = false)
    private LearningSituationEntity situation;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 8)
    @Builder.Default
    private String level = "B1";

    @Column(name = "scene_type", nullable = false, length = 20)
    @Builder.Default
    private String sceneType = "DIALOGUE";

    @Column(nullable = false, length = 360)
    private String summary;

    @Column(name = "language_code", nullable = false, length = 16)
    @Builder.Default
    private String languageCode = "en";

    @Column(name = "lines_json", nullable = false, columnDefinition = "TEXT")
    private String linesJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
