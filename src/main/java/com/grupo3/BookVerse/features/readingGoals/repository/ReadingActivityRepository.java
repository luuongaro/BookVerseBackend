package com.grupo3.BookVerse.features.readingGoals.repository;

import com.grupo3.BookVerse.features.readingGoals.domain.ReadingActivityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadingActivityRepository
        extends JpaRepository<ReadingActivityEntity, Long> {

    Optional<ReadingActivityEntity> findByUserIdExternalAndActivityDate(
            UUID userId,
            LocalDate activityDate
    );

    List<ReadingActivityEntity> findByUserIdExternalOrderByActivityDateAsc(
            UUID userId
    );
}
