package com.grupo3.BookVerse.features.readingGoals.dto;

import java.util.UUID;

public record ReadingGoalResponseDto(

        UUID idExternal,
        Integer year,
        Integer targetBooks,

        long completedBooks,
        long remainingBooks,
        double percentage,

        long expectedByToday,
        long differenceFromExpected

) {
}