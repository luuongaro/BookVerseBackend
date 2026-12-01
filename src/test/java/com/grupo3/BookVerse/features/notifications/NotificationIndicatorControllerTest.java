package com.grupo3.BookVerse.features.notifications;

import com.grupo3.BookVerse.features.users.domain.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.junit.jupiter.api.Assertions.*;

class NotificationIndicatorControllerTest {
    JdbcTemplate jdbc;
    NotificationIndicatorController controller;
    UserEntity user = UserEntity.builder().id(1L).build();

    @BeforeEach void setup() {
        jdbc = new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:indicator;DB_CLOSE_DELAY=-1", "sa", ""));
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("CREATE TABLE friendships (user_low_id BIGINT, user_high_id BIGINT, requester_id BIGINT, status VARCHAR)");
        jdbc.execute("CREATE TABLE reading_groups (id BIGINT, created_by_user_id BIGINT, is_active BOOLEAN)");
        jdbc.execute("CREATE TABLE group_reading_cycles (id BIGINT, status VARCHAR)");
        jdbc.execute("CREATE TABLE group_goals (group_id BIGINT, reading_cycle_id BIGINT, status VARCHAR, target_date DATE)");
        jdbc.execute("CREATE TABLE group_membership_requests (group_id BIGINT, target_user_id BIGINT, type VARCHAR, status VARCHAR)");
        jdbc.execute("CREATE TABLE stories (id BIGINT, is_deleted BOOLEAN, is_hidden BOOLEAN, moderation_removed BOOLEAN)");
        jdbc.execute("CREATE TABLE chapters (id BIGINT, story_id BIGINT, is_published BOOLEAN, is_deleted BOOLEAN)");
        jdbc.execute("CREATE TABLE chapter_notifications (user_id BIGINT, chapter_id BIGINT, is_read BOOLEAN)");
        controller = new NotificationIndicatorController(jdbc);
    }
    @Test void friendshipOnlyForRecipientAndPending() {
        jdbc.update("INSERT INTO friendships VALUES (1, 2, 1, 'PENDING'), (2, 3, 2, 'PENDING'), (1, 3, 3, 'ACCEPTED')");
        assertFalse(controller.pending(user).friends());
        jdbc.update("INSERT INTO friendships VALUES (1, 4, 4, 'PENDING')");
        assertTrue(controller.pending(user).friends());
    }
    @Test void groupInvitationAndActiveOwnedGroupRequest() {
        jdbc.update("INSERT INTO reading_groups VALUES (1, 1, true), (2, 1, false), (3, 2, true)");
        jdbc.update("INSERT INTO group_membership_requests VALUES (2, 3, 'JOIN_REQUEST', 'PENDING'), (3, 3, 'JOIN_REQUEST', 'PENDING'), (1, 2, 'INVITATION', 'PENDING')");
        assertFalse(controller.pending(user).groups());
        jdbc.update("INSERT INTO group_membership_requests VALUES (1, 3, 'JOIN_REQUEST', 'PENDING')");
        assertTrue(controller.pending(user).groups());
        jdbc.update("DELETE FROM group_membership_requests WHERE type = 'JOIN_REQUEST'");
        jdbc.update("INSERT INTO group_membership_requests VALUES (3, 1, 'INVITATION', 'PENDING')");
        assertTrue(controller.pending(user).groups());
    }
    @Test void chaptersRequireUnreadVisiblePublishedContentForCurrentUser() {
        jdbc.update("INSERT INTO stories VALUES (1, false, false, false), (2, false, true, false)");
        jdbc.update("INSERT INTO chapters VALUES (1, 1, true, false), (2, 1, false, false), (3, 2, true, false)");
        jdbc.update("INSERT INTO chapter_notifications VALUES (1, 1, true), (2, 1, false), (1, 2, false), (1, 3, false)");
        assertFalse(controller.pending(user).chapters());
        jdbc.update("UPDATE chapter_notifications SET is_read = false WHERE user_id = 1 AND chapter_id = 1");
        assertTrue(controller.pending(user).chapters());
    }

    @Test void overdueGoalsRequireActiveGoalCycleAndGroupOwnedByCurrentUser() {
        jdbc.update("INSERT INTO reading_groups VALUES (1, 1, true), (2, 1, false), (3, 2, true)");
        jdbc.update("INSERT INTO group_reading_cycles VALUES (1, 'ACTIVE'), (2, 'PLANNED')");
        jdbc.update("""
                INSERT INTO group_goals VALUES
                (1, 1, 'ACTIVE', CURRENT_DATE),
                (1, 1, 'COMPLETED', CURRENT_DATE - 1),
                (1, 2, 'ACTIVE', CURRENT_DATE - 1),
                (2, 1, 'ACTIVE', CURRENT_DATE - 1),
                (3, 1, 'ACTIVE', CURRENT_DATE - 1)
                """);
        assertFalse(controller.pending(user).overdueGoals());

        jdbc.update("INSERT INTO group_goals VALUES (1, 1, 'ACTIVE', CURRENT_DATE - 1)");
        assertTrue(controller.pending(user).overdueGoals());
    }
}
