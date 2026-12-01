package com.grupo3.BookVerse.features.notifications;

import com.grupo3.BookVerse.features.users.domain.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class NotificationIndicatorController {
    private final JdbcTemplate jdbc;

    public record Pending(
            boolean friends,
            boolean groups,
            boolean chapters,
            boolean overdueGoals
    ) {}

    public record OverdueGoalNotice(
            UUID groupId,
            String groupName,
            UUID goalId,
            LocalDate targetDate
    ) {}

    @GetMapping("/pending")
    public Pending pending(@AuthenticationPrincipal UserEntity user) {
        return jdbc.queryForObject("""
            SELECT EXISTS (
                SELECT 1 FROM friendships f WHERE f.status = 'PENDING'
                AND (f.user_low_id = ? OR f.user_high_id = ?) AND f.requester_id <> ?
            ) AS friends,
            (EXISTS (
                SELECT 1 FROM group_membership_requests r WHERE r.status = 'PENDING'
                AND r.type = 'INVITATION' AND r.target_user_id = ?
            ) OR EXISTS (
                SELECT 1 FROM group_membership_requests r JOIN reading_groups g ON g.id = r.group_id
                WHERE r.status = 'PENDING' AND r.type = 'JOIN_REQUEST'
                AND g.created_by_user_id = ? AND g.is_active = true
            )) AS groups,
            EXISTS (
                SELECT 1 FROM chapter_notifications n JOIN chapters c ON c.id = n.chapter_id
                JOIN stories s ON s.id = c.story_id
                WHERE n.user_id = ? AND n.is_read = false AND c.is_published = true AND c.is_deleted = false
                AND s.is_deleted = false AND s.is_hidden = false AND s.moderation_removed = false
            ) AS chapters,
            EXISTS (
                SELECT 1
                FROM group_goals goal
                JOIN reading_groups g ON g.id = goal.group_id
                JOIN group_reading_cycles cycle ON cycle.id = goal.reading_cycle_id
                WHERE g.created_by_user_id = ?
                  AND g.is_active = true
                  AND cycle.status = 'ACTIVE'
                  AND goal.status = 'ACTIVE'
                  AND goal.target_date < CURRENT_DATE
            ) AS overdue_goals
            """,
            (rs, row) -> new Pending(
                    rs.getBoolean("friends"),
                    rs.getBoolean("groups"),
                    rs.getBoolean("chapters"),
                    rs.getBoolean("overdue_goals")
            ),
            user.getId(), user.getId(), user.getId(),
            user.getId(), user.getId(), user.getId(), user.getId()
        );
    }

    @GetMapping("/overdue-goals")
    public List<OverdueGoalNotice> overdueGoals(
            @AuthenticationPrincipal UserEntity user
    ) {
        return jdbc.query("""
            SELECT
                g.id_external AS group_id,
                g.name AS group_name,
                goal.id_external AS goal_id,
                goal.target_date AS target_date
            FROM group_goals goal
            JOIN reading_groups g ON g.id = goal.group_id
            JOIN group_reading_cycles cycle ON cycle.id = goal.reading_cycle_id
            WHERE g.created_by_user_id = ?
              AND g.is_active = true
              AND cycle.status = 'ACTIVE'
              AND goal.status = 'ACTIVE'
              AND goal.target_date < CURRENT_DATE
            ORDER BY goal.target_date ASC
            """,
            (rs, row) -> new OverdueGoalNotice(
                    rs.getObject("group_id", UUID.class),
                    rs.getString("group_name"),
                    rs.getObject("goal_id", UUID.class),
                    rs.getObject("target_date", LocalDate.class)
            ),
            user.getId()
        );
    }
}
