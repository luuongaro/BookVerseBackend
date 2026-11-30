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
import java.util.List;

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

        List<ReadingActivityEntity> activities =
                readingActivityRepository
                        .findByUserIdExternalOrderByActivityDateAsc(
                                user.getIdExternal()
                        );

        if (activities.isEmpty()) {
            return new ReadingStreakResponseDto(
                    0,
                    0,
                    0,
                    null
            );
        }

        long longestStreak = calculateLongestStreak(activities);
        long currentStreak = calculateCurrentStreak(activities);

        LocalDate lastActivityDate =
                activities.getLast().getActivityDate();

        return new ReadingStreakResponseDto(
                currentStreak,
                longestStreak,
                activities.size(),
                lastActivityDate
        );
    }

    private long calculateLongestStreak(
            List<ReadingActivityEntity> activities
    ) {
        long longest = 1;
        long current = 1;

        for (int i = 1; i < activities.size(); i++) {

            LocalDate previous =
                    activities.get(i - 1).getActivityDate();

            LocalDate currentDate =
                    activities.get(i).getActivityDate();

            if (previous.plusDays(1).equals(currentDate)) {
                current++;
                longest = Math.max(longest, current);
            } else {
                current = 1;
            }
        }

        return longest;
    }

    private long calculateCurrentStreak(
            List<ReadingActivityEntity> activities
    ) {
        LocalDate today = LocalDate.now();

        LocalDate lastActivity =
                activities.getLast().getActivityDate();

        /*
         * Si leyó hoy, la racha está vigente.
         * Si la última actividad fue ayer, todavía no perdió
         * la racha durante el día actual.
         */
        if (!lastActivity.equals(today)
                && !lastActivity.equals(today.minusDays(1))) {
            return 0;
        }

        long streak = 1;

        for (int i = activities.size() - 1; i > 0; i--) {

            LocalDate current =
                    activities.get(i).getActivityDate();

            LocalDate previous =
                    activities.get(i - 1).getActivityDate();

            if (!previous.plusDays(1).equals(current)) {
                break;
            }

            streak++;
        }

        return streak;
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