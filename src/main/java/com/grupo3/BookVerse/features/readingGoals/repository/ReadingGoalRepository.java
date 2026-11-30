package com.grupo3.BookVerse.features.readingGoals.repository;

import com.grupo3.BookVerse.features.readingGoals.domain.ReadingGoalEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadingGoalRepository extends JpaRepository<ReadingGoalEntity, Long> {

    Optional<ReadingGoalEntity> findByUserIdExternalAndYear(
            UUID userId,
            Integer year
    );

    boolean existsByUserIdExternalAndYear(
            UUID userId,
            Integer year
    );

    List<ReadingGoalEntity> findByUserIdExternalOrderByYearDesc(
            UUID userId
    );
}