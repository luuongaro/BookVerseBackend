package com.grupo3.BookVerse.features.chapternotifications;

import com.grupo3.BookVerse.features.users.domain.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChapterNotificationService {
    private final JdbcTemplate jdbc;

    // Invoked in the same transaction as the chapter publication.
    public void published(long chapterId, long storyId) {
        jdbc.update("""
            INSERT INTO chapter_notifications (id_external, user_id, chapter_id)
            SELECT gen_random_uuid(), rs.user_id, ?
            FROM reading_statuses rs
            JOIN users u ON u.id = rs.user_id
            JOIN stories s ON s.id = rs.story_id
            WHERE rs.story_id = ? AND rs.status = 'IN_PROGRESS'
              AND u.status = 'ACTIVE' AND rs.user_id <> s.author_id
            ON CONFLICT (user_id, chapter_id) DO NOTHING
            """, chapterId, storyId);
    }

    public record Notice(UUID id, UUID storyId, UUID chapterId, String storyTitle,
                         String chapterTitle, LocalDateTime createdAt, boolean read) {}

    @Transactional(readOnly = true)
    public List<Notice> list(UserEntity user) {
        return jdbc.query("""
            SELECT n.id_external, s.id_external AS story_id, c.id_external AS chapter_id,
                   s.title AS story_title, c.title AS chapter_title, n.created_at, n.is_read
            FROM chapter_notifications n
            JOIN chapters c ON c.id = n.chapter_id
            JOIN stories s ON s.id = c.story_id
            WHERE n.user_id = ? AND c.is_published = true AND c.is_deleted = false
              AND s.is_deleted = false AND s.is_hidden = false AND s.moderation_removed = false
            ORDER BY n.is_read ASC, n.created_at DESC, n.id DESC
            LIMIT 100
            """, (rs, row) -> new Notice(rs.getObject("id_external", UUID.class),
                rs.getObject("story_id", UUID.class), rs.getObject("chapter_id", UUID.class),
                rs.getString("story_title"), rs.getString("chapter_title"),
                rs.getTimestamp("created_at").toLocalDateTime(), rs.getBoolean("is_read")), user.getId());
    }

    @Transactional
    public void markRead(UserEntity user, UUID id) {
        jdbc.update("UPDATE chapter_notifications SET is_read = true WHERE id_external = ? AND user_id = ?", id, user.getId());
    }
}
