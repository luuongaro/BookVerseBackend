package com.grupo3.BookVerse.features.readingGoals.domain;

import com.grupo3.BookVerse.features.users.domain.UserEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "reading_story_goals", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "year"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StoryGoalEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private UserEntity user;
    @Column(nullable = false) private Integer year;
    @Column(name = "target_stories", nullable = false) private Integer targetStories;
}
