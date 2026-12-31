package com.linguanova.idiomago.persistence.entity.learning;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "interview_activity")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InterviewActivityEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String domain = "SOFTWARE_DEV";

    @Column(name = "role_focus", nullable = false, length = 24)
    @Builder.Default
    private String roleFocus = "GENERAL";

    @Column(nullable = false, length = 24)
    private String category;

    @Column(name = "activity_type", nullable = false, length = 24)
    private String activityType;

    @Column(nullable = false, length = 8)
    @Builder.Default
    private String level = "B1";

    @Column(name = "language_code", nullable = false, length = 16)
    @Builder.Default
    private String languageCode = "en";

    @Column(name = "native_language_code", nullable = false, length = 16)
    @Builder.Default
    private String nativeLanguageCode = "es";

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "prompt_es", nullable = false, columnDefinition = "TEXT")
    private String promptEs;

    @Column(name = "prompt_target", columnDefinition = "TEXT")
    private String promptTarget;

    @Column(name = "sample_answer", nullable = false, columnDefinition = "TEXT")
    private String sampleAnswer;

    @Column(name = "sample_answer_es", columnDefinition = "TEXT")
    private String sampleAnswerEs;

    @Column(name = "tip_es", length = 400)
    private String tipEs;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String payloadJson = "{}";

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private Integer sortOrder = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
