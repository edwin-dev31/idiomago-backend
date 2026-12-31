package com.linguanova.idiomago.persistence.entity.learning;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "learning_challenge")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningChallengeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "situation_id")
    private LearningSituationEntity situation;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 360)
    private String description;

    @Column(name = "challenge_type", nullable = false, length = 32)
    private String challengeType;

    @Column(name = "target_count", nullable = false)
    @Builder.Default
    private Integer targetCount = 5;

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String icon = "trophy";

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private Integer sortOrder = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
