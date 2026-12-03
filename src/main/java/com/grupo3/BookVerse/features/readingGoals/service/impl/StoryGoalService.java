package com.grupo3.BookVerse.features.readingGoals.service.impl;

import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.features.readingGoals.domain.StoryGoalEntity;
import com.grupo3.BookVerse.features.readingGoals.dto.StoryGoalDto;
import com.grupo3.BookVerse.features.readingGoals.repository.StoryGoalRepository;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingCompletionRepository;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEnum;
import com.grupo3.BookVerse.features.status.repository.ReadingStatusRepository;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;

@Service @RequiredArgsConstructor
public class StoryGoalService {
    private final StoryGoalRepository goals;
    private final ReadingStatusRepository readings;
    private final ReadingCompletionRepository completions;

    @Transactional(readOnly = true)
    public StoryGoalDto get(int year) {
        validateYear(year);
        var user = user();
        boolean eligible = readings.countAvailableStoriesForUser(user.getIdExternal()) > 0;
        var goal = goals.findByUserIdExternalAndYear(user.getIdExternal(), year).orElse(null);
        return response(user, year, eligible, goal);
    }

    @Transactional
    public StoryGoalDto save(int year, int target) {
        validateYear(year);
        if (target < 1) throw new BadRequestException("Target must be positive");
        var user = user();
        if (readings.countAvailableStoriesForUser(user.getIdExternal()) == 0)
            throw new BadRequestException("Save a story to your library first");
        var goal = goals.findByUserIdExternalAndYear(user.getIdExternal(), year)
                .orElseGet(() -> StoryGoalEntity.builder().user(user).year(year).build());
        goal.setTargetStories(target);
        return response(user, year, true, goals.save(goal));
    }

    private StoryGoalDto response(UserEntity user, int year, boolean eligible, StoryGoalEntity goal) {
        if (goal == null) return new StoryGoalDto(eligible, year, null, 0, 0, 0);
        var start = LocalDate.of(year, 1, 1).atStartOfDay();
        long completed = completions.countStories(user.getIdExternal(), start, start.plusYears(1));
        int target = goal.getTargetStories();
        return new StoryGoalDto(eligible, year, target, completed, Math.max(0, target - completed),
                Math.round(Math.min(100.0, completed * 100.0 / target) * 10.0) / 10.0);
    }
    private void validateYear(int year) { if (year < 2026 || year > 2100) throw new BadRequestException("Invalid year"); }
    private UserEntity user() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserEntity user)) throw new AccessDeniedException("Authenticated user not found");
        return user;
    }
}
