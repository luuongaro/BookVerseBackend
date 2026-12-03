package com.grupo3.BookVerse.features.status.repository;

import com.grupo3.BookVerse.features.status.domain.ReadingStatusEntity;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadingStatusRepository extends JpaRepository<ReadingStatusEntity, Long> {

    @EntityGraph(attributePaths = {"book", "story", "story.author"})
    @Query("""
        SELECT rs FROM ReadingStatusEntity rs
        LEFT JOIN rs.book b LEFT JOIN rs.story s
        WHERE rs.user.id = :userId AND rs.status IN :statuses
          AND ((b.id IS NOT NULL AND b.deleted = false)
            OR (s.id IS NOT NULL AND s.deleted = false AND s.hidden = false AND s.moderationRemoved = false
                AND EXISTS (SELECT c.id FROM ChapterEntity c WHERE c.story = s AND c.published = true AND c.deleted = false)))
        ORDER BY rs.updatedAt DESC, rs.id DESC
        """)
    Page<ReadingStatusEntity> findPublicLibrary(@Param("userId") Long userId,
            @Param("statuses") List<ReadingStatusEnum> statuses, Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "book", "book.authors", "story", "story.author"})
    @Query("SELECT DISTINCT r FROM ReadingStatusEntity r WHERE r.user.id = :userId ORDER BY r.id")
    List<ReadingStatusEntity> findShelfByUserId(@Param("userId") Long userId);

    long countByUserIdAndStatusIn(Long userId, List<ReadingStatusEnum> statuses);

    Optional<ReadingStatusEntity> findByIdExternal(UUID idExternal);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReadingStatusEntity r WHERE r.idExternal = :idExternal")
    Optional<ReadingStatusEntity> findByIdExternalForUpdate(@Param("idExternal") UUID idExternal);

    List<ReadingStatusEntity> findByUserIdExternal(UUID userId);

    @Query("SELECT COUNT(r) FROM ReadingStatusEntity r JOIN r.story s WHERE r.user.idExternal = :userId AND s.deleted = false AND s.hidden = false AND s.moderationRemoved = false")
    long countAvailableStoriesForUser(@Param("userId") UUID userId);

    @Query("SELECT COUNT(r) FROM ReadingStatusEntity r JOIN r.story s WHERE r.user.idExternal = :userId AND r.status = :status AND r.finishedAt >= :startDate AND r.finishedAt < :endDate AND s.deleted = false AND s.hidden = false AND s.moderationRemoved = false")
    long countCompletedStoriesForGoal(@Param("userId") UUID userId, @Param("status") ReadingStatusEnum status,
            @Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    @Query("SELECT DISTINCT b.categories FROM ReadingStatusEntity r JOIN r.book b WHERE r.user.idExternal = :userId AND b.deleted = false AND b.categories IS NOT NULL")
    List<String> findBookCategoriesForUser(@Param("userId") UUID userId);

    @Query("SELECT DISTINCT s.genre FROM ReadingStatusEntity r JOIN r.story s WHERE r.user.idExternal = :userId AND s.deleted = false AND s.hidden = false AND s.moderationRemoved = false AND s.genre IS NOT NULL")
    List<String> findStoryGenresForUser(@Param("userId") UUID userId);

    List<ReadingStatusEntity> findByUserIdExternalInAndBookIdExternal(
            List<UUID> userIds,
            UUID bookId
    );

    List<ReadingStatusEntity> findByUserIdExternalInAndStoryIdExternal(
            List<UUID> userIds,
            UUID storyId
    );

    @Query("""
            SELECT COUNT(DISTINCT rs.story.id)
            FROM ReadingStatusEntity rs
            WHERE rs.user.idExternal = :userId
              AND rs.story IS NOT NULL
              AND rs.story.author.id <> rs.user.id
              AND rs.status IN :activeStatuses
            """)
    long countDistinctActiveStoriesByUserExcludingOwnStories(
            @Param("userId") UUID userId,
            @Param("activeStatuses") List<ReadingStatusEnum> activeStatuses
    );

    @Query("""
            SELECT COUNT(DISTINCT rs.story.id)
            FROM ReadingStatusEntity rs
            WHERE rs.user.idExternal = :userId
              AND rs.story IS NOT NULL
              AND rs.story.author.id <> rs.user.id
              AND rs.status IN :activeStatuses
              AND rs.idExternal <> :readingStatusId
            """)
    long countDistinctActiveStoriesByUserExcludingOwnStoriesAndCurrentStatus(
            @Param("userId") UUID userId,
            @Param("activeStatuses") List<ReadingStatusEnum> activeStatuses,
            @Param("readingStatusId") UUID readingStatusId
    );

    @Query("""
            SELECT CASE WHEN COUNT(rs) > 0 THEN true ELSE false END
            FROM ReadingStatusEntity rs
            WHERE rs.user.idExternal = :userId
              AND rs.story.idExternal = :storyId
              AND rs.status IN :activeStatuses
            """)
    boolean existsActiveReadingByUserAndStory(
            @Param("userId") UUID userId,
            @Param("storyId") UUID storyId,
            @Param("activeStatuses") List<ReadingStatusEnum> activeStatuses
    );

    @Query("""
            SELECT CASE WHEN COUNT(rs) > 0 THEN true ELSE false END
            FROM ReadingStatusEntity rs
            WHERE rs.user.idExternal = :userId
              AND rs.story.idExternal = :storyId
              AND rs.status IN :activeStatuses
              AND rs.idExternal <> :readingStatusId
            """)
    boolean existsActiveReadingByUserAndStoryAndCurrentStatusNot(
            @Param("userId") UUID userId,
            @Param("storyId") UUID storyId,
            @Param("activeStatuses") List<ReadingStatusEnum> activeStatuses,
            @Param("readingStatusId") UUID readingStatusId
    );
    boolean existsByUser_IdExternalAndBook_IdExternal(
            UUID userId,
            UUID bookId
    );

    boolean existsByUser_IdExternalAndStory_IdExternal(
            UUID userId,
            UUID storyId
    );

    Optional<ReadingStatusEntity> findByUserIdExternalAndBookIdExternal(
            UUID userId,
            UUID bookId
    );

    boolean existsByUser_IdExternalAndBook_IdExternalAndIdExternalNot(
            UUID userId,
            UUID bookId,
            UUID readingStatusId
    );

    boolean existsByUser_IdExternalAndStory_IdExternalAndIdExternalNot(
            UUID userId,
            UUID storyId,
            UUID readingStatusId
    );


    Optional<ReadingStatusEntity>
    findByUserIdExternalAndStoryIdExternal(
            UUID userId,
            UUID storyId
    );

    @Query("""
        SELECT COUNT(rs)
        FROM ReadingStatusEntity rs
        JOIN rs.book b
        WHERE rs.user.idExternal = :userId
          AND b.deleted = false
          AND rs.status = :status
          AND rs.finishedAt >= :startDate
          AND rs.finishedAt < :endDate
        """)
    long countFinishedBooksByUserAndDateRange(
            @Param("userId") UUID userId,
            @Param("status") ReadingStatusEnum status,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate
    );

    @Query("""
        SELECT COUNT(rs)
        FROM ReadingStatusEntity rs
        JOIN rs.book b
        WHERE rs.user.idExternal = :userId
          AND rs.status = :status
          AND rs.finishedAt >= :startDate
          AND rs.finishedAt < :endDate
          AND b.deleted = false
          AND LOWER(b.categories) LIKE LOWER(CONCAT('%', :theme, '%'))
        """)
    long countFinishedBooksByCategoryAndDateRange(
            @Param("userId") UUID userId,
            @Param("status") ReadingStatusEnum status,
            @Param("theme") String theme,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate
    );

    @Query("""
        SELECT COUNT(rs)
        FROM ReadingStatusEntity rs
        JOIN rs.story s
        WHERE rs.user.idExternal = :userId
          AND rs.status = :status
          AND rs.finishedAt >= :startDate
          AND rs.finishedAt < :endDate
          AND s.deleted = false
          AND s.hidden = false
          AND LOWER(s.genre) = LOWER(:theme)
        """)
    long countFinishedStoriesByGenreAndDateRange(
            @Param("userId") UUID userId,
            @Param("status") ReadingStatusEnum status,
            @Param("theme") String theme,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate
    );

    @Query("""
        SELECT COUNT(rs)
        FROM ReadingStatusEntity rs
        JOIN rs.story s
        WHERE rs.user.idExternal = :userId
          AND rs.status = :status
          AND rs.finishedAt >= :startDate
          AND rs.finishedAt < :endDate
          AND s.deleted = false
          AND s.hidden = false
        """)
    long countFinishedStoriesByDateRange(
            @Param("userId") UUID userId,
            @Param("status") ReadingStatusEnum status,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate
    );

    @Query("""
        SELECT YEAR(rs.finishedAt), COUNT(rs)
        FROM ReadingStatusEntity rs
        JOIN rs.book b
        WHERE rs.user.idExternal = :userId
          AND b.deleted = false
          AND rs.status = :status
          AND rs.finishedAt IS NOT NULL
        GROUP BY YEAR(rs.finishedAt)
        """)
    List<Object[]> countFinishedBooksByUserGroupedByYear(
            @Param("userId") UUID userId,
            @Param("status") ReadingStatusEnum status
    );

    @EntityGraph(attributePaths = {"book", "story"})
    @Query("""
        SELECT rs
        FROM ReadingStatusEntity rs
        LEFT JOIN rs.book b
        LEFT JOIN rs.story s
        WHERE rs.user.idExternal = :userId
          AND rs.status = :status
          AND rs.finishedAt >= :startDate
          AND rs.finishedAt < :endDate
          AND (
                (b IS NOT NULL AND b.deleted = false)
                OR
                (
                    s IS NOT NULL
                    AND s.deleted = false
                    AND s.hidden = false
                    AND s.moderationRemoved = false
                )
          )
        ORDER BY rs.finishedAt DESC
        """)
    List<ReadingStatusEntity> findFinishedReadingsByUserAndDateRange(
            @Param("userId") UUID userId,
            @Param("status") ReadingStatusEnum status,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate
    );

    @Query(
            value = """
                SELECT rs
                FROM ReadingStatusEntity rs
                JOIN FETCH rs.book b
                WHERE rs.user.idExternal = :userId
                  AND rs.status = :status
                  AND rs.finishedAt >= :startDate
                  AND rs.finishedAt < :endDate
                  AND b.deleted = false
                ORDER BY rs.finishedAt DESC
                """,
            countQuery = """
                SELECT COUNT(rs)
                FROM ReadingStatusEntity rs
                JOIN rs.book b
                WHERE rs.user.idExternal = :userId
                  AND rs.status = :status
                  AND rs.finishedAt >= :startDate
                  AND rs.finishedAt < :endDate
                  AND b.deleted = false
                """
    )
    Page<ReadingStatusEntity> findFinishedBooksByUserAndDateRange(
            @Param("userId") UUID userId,
            @Param("status") ReadingStatusEnum status,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate,
            Pageable pageable
    );
}
