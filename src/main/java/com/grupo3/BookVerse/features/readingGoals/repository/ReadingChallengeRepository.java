package com.grupo3.BookVerse.features.readingGoals.repository;

import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadingChallengeRepository
        extends JpaRepository<ReadingChallengeEntity, Long> {

    Optional<ReadingChallengeEntity>
    findByIdExternalAndUserIdExternal(
            UUID challengeId,
            UUID userId
    );

    List<ReadingChallengeEntity>
    findByUserIdExternalOrderByStartDateDesc(
            UUID userId
    );
}