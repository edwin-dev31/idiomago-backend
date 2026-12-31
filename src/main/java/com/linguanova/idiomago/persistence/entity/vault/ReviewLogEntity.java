package com.linguanova.idiomago.persistence.entity.vault;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;

import com.linguanova.idiomago.util.enums.ExerciseMode;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import com.linguanova.idiomago.util.enums.ReviewRating;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "review_logs")
public class ReviewLogEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "learning_item_id", nullable = false)
	private LearningItemEntity learningItem;

	@Enumerated(EnumType.STRING)
	@Column(name = "exercise_mode", nullable = false, length = 30)
	private ExerciseMode exerciseMode;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private ReviewRating rating;

	@Column(name = "previous_interval_days", nullable = false)
	private Integer previousIntervalDays;

	@Column(name = "new_interval_days", nullable = false)
	private Integer newIntervalDays;

	@Enumerated(EnumType.STRING)
	@Column(name = "previous_status", nullable = false, length = 20)
	private MasteryStatus previousStatus;

	@Enumerated(EnumType.STRING)
	@Column(name = "new_status", nullable = false, length = 20)
	private MasteryStatus newStatus;

	@Column(name = "reviewed_at", nullable = false, updatable = false)
	private LocalDateTime reviewedAt = LocalDateTime.now();

	@PrePersist
	public void onPrePersist() {
		if (this.reviewedAt == null) {
			this.reviewedAt = LocalDateTime.now();
		}
	}
}
