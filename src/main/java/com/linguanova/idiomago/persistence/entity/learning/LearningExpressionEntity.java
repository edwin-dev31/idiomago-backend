package com.linguanova.idiomago.persistence.entity.learning;

import com.linguanova.idiomago.util.enums.ExpressionRegister;
import com.linguanova.idiomago.util.enums.ExpressionType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "learning_expression",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_learning_expression_lang_expr_type",
                columnNames = {"language_code", "expression", "type"}
        )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningExpressionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "situation_id", nullable = false)
    private LearningSituationEntity situation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ExpressionType type;

    @Column(name = "language_code", nullable = false, length = 16)
    @Builder.Default
    private String languageCode = "en";

    @Column(nullable = false, length = 200)
    private String expression;

    @Column(name = "base_verb", length = 40)
    private String baseVerb;

    @Column(name = "meaning_es", nullable = false, length = 320)
    private String meaningEs;

    @Column(name = "literal_meaning", length = 320)
    private String literalMeaning;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ExpressionRegister register = ExpressionRegister.NEUTRAL;

    @Column(name = "example_sentence", nullable = false, columnDefinition = "TEXT")
    private String exampleSentence;

    @Column(name = "example_translation", nullable = false, columnDefinition = "TEXT")
    private String exampleTranslation;

    @Column(name = "nuance_note", length = 400)
    private String nuanceNote;

    @Column(name = "audio_url", length = 512)
    private String audioUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();
}
