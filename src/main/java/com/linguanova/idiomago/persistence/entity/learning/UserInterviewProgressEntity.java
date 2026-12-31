package com.linguanova.idiomago.persistence.entity.learning;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "user_interview_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_user_interview_activity",
                columnNames = {"user_id", "activity_id"}
        )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserInterviewProgressEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private InterviewActivityEntity activity;

    @Column(nullable = false)
    @Builder.Default
    private Boolean completed = false;

    @Column(name = "best_score", nullable = false)
    @Builder.Default
    private Integer bestScore = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer attempts = 0;

    @Column(name = "last_answer", columnDefinition = "TEXT")
    private String lastAnswer;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();
}
