package com.grupo3.BookVerse.features.readingGoals.repository;

import com.grupo3.BookVerse.features.readingGoals.domain.ReadingActivityEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface ReadingActivityRepository
        extends JpaRepository<ReadingActivityEntity, Long> {

    Optional<ReadingActivityEntity> findByUserIdExternalAndActivityDate(
            UUID userId,
            LocalDate activityDate
    );

    @Query(
            value = """
                WITH ordered_activities AS (
                    SELECT
                        ra.activity_date,
                        ra.activity_date
                            - CAST(
                                ROW_NUMBER() OVER (
                                    ORDER BY ra.activity_date
                                ) AS INTEGER
                              ) AS streak_group
                    FROM reading_activities ra
                    JOIN users u
                      ON u.id = ra.user_id
                    WHERE u.id_external = :userId
                ),
                streaks AS (
                    SELECT
                        MIN(activity_date) AS start_date,
                        MAX(activity_date) AS end_date,
                        COUNT(*) AS streak_length
                    FROM ordered_activities
                    GROUP BY streak_group
                )
                SELECT
                    CASE
                        WHEN MAX(end_date) = :today
                          OR MAX(end_date) = :yesterday
                        THEN COALESCE(
                            MAX(
                                CASE
                                    WHEN end_date = (
                                        SELECT MAX(end_date)
                                        FROM streaks
                                    )
                                    THEN streak_length
                                    ELSE 0
                                END
                            ),
                            0
                        )
                        ELSE 0
                    END AS currentStreak,
                    COALESCE(MAX(streak_length), 0) AS longestStreak,
                    (
                        SELECT COUNT(*)
                        FROM ordered_activities
                    ) AS totalActiveDays,
                    MAX(end_date) AS lastActivityDate
                FROM streaks
                """,
            nativeQuery = true
    )
    ReadingStreakProjection calculateStreak(
            @Param("userId") UUID userId,
            @Param("today") LocalDate today,
            @Param("yesterday") LocalDate yesterday
    );
}
