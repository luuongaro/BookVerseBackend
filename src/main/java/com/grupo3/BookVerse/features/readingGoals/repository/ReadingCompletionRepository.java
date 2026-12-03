package com.grupo3.BookVerse.features.readingGoals.repository;

import com.grupo3.BookVerse.features.readingGoals.domain.ReadingCompletionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadingCompletionRepository extends JpaRepository<ReadingCompletionEntity, Long> {
    @Query("SELECT YEAR(c.finishedAt), COUNT(c) FROM ReadingCompletionEntity c JOIN c.book b WHERE c.user.idExternal = :userId AND b.deleted = false GROUP BY YEAR(c.finishedAt)")
    List<Object[]> countBooksGroupedByYear(@Param("userId") UUID userId);

    @Query("SELECT COUNT(c) FROM ReadingCompletionEntity c JOIN c.book b WHERE c.user.idExternal = :userId AND b.deleted = false AND c.finishedAt >= :startDate AND c.finishedAt < :endDate")
    long countBooks(@Param("userId") UUID userId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(c) FROM ReadingCompletionEntity c JOIN c.story s WHERE c.user.idExternal = :userId AND s.deleted = false AND s.hidden = false AND s.moderationRemoved = false AND c.finishedAt >= :startDate AND c.finishedAt < :endDate")
    long countStories(@Param("userId") UUID userId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @EntityGraph(attributePaths = {"book", "story"})
    @Query("SELECT c FROM ReadingCompletionEntity c LEFT JOIN c.book b LEFT JOIN c.story s WHERE c.user.idExternal = :userId AND c.finishedAt >= :startDate AND c.finishedAt < :endDate AND ((b IS NOT NULL AND b.deleted = false) OR (s IS NOT NULL AND s.deleted = false AND s.hidden = false AND s.moderationRemoved = false)) ORDER BY c.finishedAt DESC, c.id DESC")
    List<ReadingCompletionEntity> findVisibleCompletions(@Param("userId") UUID userId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query(value = "SELECT c FROM ReadingCompletionEntity c JOIN FETCH c.book b WHERE c.user.idExternal = :userId AND b.deleted = false AND c.finishedAt >= :startDate AND c.finishedAt < :endDate ORDER BY c.finishedAt DESC, c.id DESC", countQuery = "SELECT COUNT(c) FROM ReadingCompletionEntity c JOIN c.book b WHERE c.user.idExternal = :userId AND b.deleted = false AND c.finishedAt >= :startDate AND c.finishedAt < :endDate")
    Page<ReadingCompletionEntity> findBookCompletions(@Param("userId") UUID userId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate, Pageable pageable);

    Optional<ReadingCompletionEntity> findFirstByUserIdExternalAndBookIdExternalAndFinishedAtOrderByIdDesc(UUID userId, UUID bookId, LocalDateTime finishedAt);
    Optional<ReadingCompletionEntity> findFirstByUserIdExternalAndStoryIdExternalAndFinishedAtOrderByIdDesc(UUID userId, UUID storyId, LocalDateTime finishedAt);
}
