package com.linguanova.idiomago.persistence.entity.vault;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;

import com.linguanova.idiomago.util.constants.SrsDefaults;
import com.linguanova.idiomago.util.enums.LearningItemType;
import com.linguanova.idiomago.util.enums.MasteryStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "learning_items")
public class LearningItemEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Enumerated(EnumType.STRING)
	@Column(name = "item_type", nullable = false, length = 20)
	private LearningItemType itemType = LearningItemType.WORD;

	@Column(name = "source_language_code", nullable = false, length = 15)
	private String sourceLanguageCode;

	@Column(name = "target_language_code", nullable = false, length = 15)
	private String targetLanguageCode;

	@Column(name = "source_text", nullable = false, columnDefinition = "TEXT")
	private String sourceText;

	@Column(name = "translated_text", nullable = false, columnDefinition = "TEXT")
	private String translatedText;

	@Column(name = "literal_translation", columnDefinition = "TEXT")
	private String literalTranslation;

	@Column(name = "context_sentence", columnDefinition = "TEXT")
	private String contextSentence;

	@Column(name = "usage_note", columnDefinition = "TEXT")
	private String usageNote;

	@Column(name = "personal_note", columnDefinition = "TEXT")
	private String personalNote;

	@Column(name = "audio_url", length = 500)
	private String audioUrl;

	@Column(name = "study_enabled", nullable = false)
	private Boolean studyEnabled = true;

	@Enumerated(EnumType.STRING)
	@Column(name = "mastery_status", nullable = false, length = 20)
	private MasteryStatus masteryStatus = MasteryStatus.NEW;

	@Column(name = "ease_factor", nullable = false)
	private Double easeFactor = SrsDefaults.INITIAL_EASE_FACTOR;

	@Column(name = "interval_days", nullable = false)
	private Integer intervalDays = SrsDefaults.INITIAL_INTERVAL_DAYS;

	@Column(name = "repetitions", nullable = false)
	private Integer repetitions = SrsDefaults.INITIAL_REPETITIONS;

	@Column(name = "lapses", nullable = false)
	private Integer lapses = SrsDefaults.INITIAL_LAPSES;

	@Column(name = "next_review_at")
	private LocalDateTime nextReviewAt;

	@Column(name = "last_reviewed_at")
	private LocalDateTime lastReviewedAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt = LocalDateTime.now();

	@ManyToMany
	@JoinTable(
		name = "collection_items",
		joinColumns = @JoinColumn(name = "learning_item_id"),
		inverseJoinColumns = @JoinColumn(name = "collection_id")
	)
	private Set<CollectionEntity> collections = new HashSet<>();

	@PrePersist
	public void onPrePersist() {
		LocalDateTime now = LocalDateTime.now();
		if (this.createdAt == null) {
			this.createdAt = now;
		}
		this.updatedAt = now;
		if (Boolean.TRUE.equals(this.studyEnabled) && this.nextReviewAt == null) {
			this.nextReviewAt = now;
		}
	}

	@PreUpdate
	public void onPreUpdate() {
		this.updatedAt = LocalDateTime.now();
	}
}
