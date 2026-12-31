package com.linguanova.idiomago.persistence.entity.vault;

import com.linguanova.idiomago.persistence.entity.auth.UserEntity;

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
@Table(
	name = "collections",
	uniqueConstraints = @UniqueConstraint(name = "uq_collections_user_name", columnNames = {"user_id", "name"})
)
public class CollectionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private UserEntity user;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 255)
	private String description;

	@Column(length = 20)
	private String color;

	@Column(length = 40)
	private String icon;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt = LocalDateTime.now();

	@ManyToMany(mappedBy = "collections")
	private Set<LearningItemEntity> items = new HashSet<>();

	@PrePersist
	public void onPrePersist() {
		if (this.createdAt == null) {
			this.createdAt = LocalDateTime.now();
		}
	}
}
