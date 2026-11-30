package com.grupo3.BookVerse.features.readingGoals.dto;

import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeType;

import java.time.LocalDate;
import java.util.UUID;

public record ReadingChallengeResponseDto(

        UUID idExternal,

        String title,
        String description,

        ReadingChallengeType challengeType,

        Integer target,
        String theme,

        LocalDate startDate,
        LocalDate endDate,

        long completed,
        long remaining,
        double percentage,

        boolean completedChallenge

) {
}