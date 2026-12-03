package com.grupo3.BookVerse.features.readingGoals.service.impl;
import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.features.readingGoals.domain.StoryGoalEntity;
import com.grupo3.BookVerse.features.readingGoals.repository.StoryGoalRepository;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingCompletionRepository;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEnum;
import com.grupo3.BookVerse.features.status.repository.ReadingStatusRepository;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StoryGoalServiceTest {
    @Mock StoryGoalRepository goals;
    @Mock ReadingStatusRepository readings;
    @Mock ReadingCompletionRepository completions;
    @InjectMocks StoryGoalService service;
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    UserEntity user() {
        var user = UserEntity.builder().idExternal(UUID.randomUUID()).build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        return user;
    }
    @Test void noSavedStoriesHidesGoalAndPreventsCreatingOne() {
        var user = user();
        when(readings.countAvailableStoriesForUser(user.getIdExternal())).thenReturn(0L);
        assertFalse(service.get(2026).eligible());
        assertThrows(BadRequestException.class, () -> service.save(2026, 12));
        verify(goals, never()).save(any());
    }
    @Test void countsOnlyCompletedStoriesInSelectedYear() {
        var user = user();
        when(readings.countAvailableStoriesForUser(user.getIdExternal())).thenReturn(4L);
        var goal = StoryGoalEntity.builder().user(user).year(2026).targetStories(12).build();
        when(goals.findByUserIdExternalAndYear(user.getIdExternal(), 2026)).thenReturn(Optional.of(goal));
        when(completions.countStories(user.getIdExternal(),
                LocalDateTime.of(2026,1,1,0,0), LocalDateTime.of(2027,1,1,0,0))).thenReturn(4L);
        var result = service.get(2026);
        assertTrue(result.eligible()); assertEquals(4, result.completed()); assertEquals(8, result.remaining()); assertEquals(33.3, result.percentage());
    }
    @Test void createsGoalWithoutTouchingBookGoal() {
        var user = user();
        when(readings.countAvailableStoriesForUser(user.getIdExternal())).thenReturn(1L);
        when(goals.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.save(2026, 10);
        assertEquals(10, result.target()); assertEquals(10, result.remaining());
    }
}
