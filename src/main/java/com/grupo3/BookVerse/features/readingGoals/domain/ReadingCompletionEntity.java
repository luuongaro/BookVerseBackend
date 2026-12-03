package com.grupo3.BookVerse.features.readingGoals.domain;

import com.grupo3.BookVerse.features.books.domain.BookEntity;
import com.grupo3.BookVerse.features.stories.domain.StoryEntity;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reading_completions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReadingCompletionEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private UserEntity user;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "book_id") private BookEntity book;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "story_id") private StoryEntity story;
    @Column(name = "finished_at", nullable = false) private LocalDateTime finishedAt;
    @Column(name = "legacy_reading_status_id", unique = true) private Long legacyReadingStatusId;
}
