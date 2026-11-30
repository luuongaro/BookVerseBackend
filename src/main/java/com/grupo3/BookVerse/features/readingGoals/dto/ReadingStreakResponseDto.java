package com.grupo3.BookVerse.features.readingGoals.dto;

import java.time.LocalDate;

public record ReadingStreakResponseDto(

        long currentStreak,
        long longestStreak,
        long totalActiveDays,
        LocalDate lastActivityDate

) {
}