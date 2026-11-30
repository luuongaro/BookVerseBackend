package com.grupo3.BookVerse.features.readingGoals.service.impl;

import com.grupo3.BookVerse.features.readingGoals.domain.ReadingActivityEntity;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingStreakResponseDto;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingActivityRepository;
import com.grupo3.BookVerse.features.readingGoals.service.ReadingActivityService;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class ReadingActivityServiceImpl
        implements ReadingActivityService {

    private final ReadingActivityRepository readingActivityRepository;

    @Override
    @Transactional
    public void recordActivity(UserEntity user) {

        LocalDate today = LocalDate.now();

        if (readingActivityRepository
                .findByUserIdExternalAndActivityDate(
                        user.getIdExternal(),
                        today
                )
                .isPresent()) {
            return;
        }

        ReadingActivityEntity activity =
                ReadingActivityEntity.builder()
                        .user(user)
                        .activityDate(today)
                        .build();

        readingActivityRepository.save(activity);
    }

    @Override
    @Transactional(readOnly = true)
    public ReadingStreakResponseDto getMyStreak() {
        UserEntity user = getAuthenticatedUser();

        LocalDate today = LocalDate.now();

        var streak =
                readingActivityRepository.calculateStreak(
                        user.getIdExternal(),
                        today,
                        today.minusDays(1)
                );

        long currentStreak =
                streak.getCurrentStreak() == null
                        ? 0L
                        : streak.getCurrentStreak().longValue();

        long longestStreak =
                streak.getLongestStreak() == null
                        ? 0L
                        : streak.getLongestStreak().longValue();

        long totalActiveDays =
                streak.getTotalActiveDays() == null
                        ? 0L
                        : streak.getTotalActiveDays().longValue();

        return new ReadingStreakResponseDto(
                currentStreak,
                longestStreak,
                totalActiveDays,
                streak.getLastActivityDate()
        );
    }


    private UserEntity getAuthenticatedUser() {

        var authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal()
                instanceof UserEntity user)) {
            throw new AccessDeniedException(
                    "Authenticated user not found"
            );
        }

        return user;
    }
}