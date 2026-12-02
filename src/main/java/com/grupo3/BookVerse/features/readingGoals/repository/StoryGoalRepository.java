package com.grupo3.BookVerse.features.readingGoals.repository;
import com.grupo3.BookVerse.features.readingGoals.domain.StoryGoalEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;
public interface StoryGoalRepository extends JpaRepository<StoryGoalEntity, Long> {
    Optional<StoryGoalEntity> findByUserIdExternalAndYear(UUID userId, Integer year);
}
