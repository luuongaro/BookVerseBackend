package com.grupo3.BookVerse.features.readingGoals.dto;

import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ReadingChallengeRequestDto(

        @NotBlank(message = "Challenge title is required")
        @Size(
                max = 100,
                message = "Challenge title must not exceed 100 characters"
        )
        String title,

        @Size(
                max = 500,
                message = "Challenge description must not exceed 500 characters"
        )
        String description,

        @NotNull(message = "Challenge type is required")
        ReadingChallengeType challengeType,

        @NotNull(message = "Challenge target is required")
        @Positive(message = "Challenge target must be greater than 0")
        Integer target,

        @Size(
                max = 80,
                message = "Challenge theme must not exceed 80 characters"
        )
        String theme,

        @NotNull(message = "Challenge start date is required")
        LocalDate startDate,

        @NotNull(message = "Challenge end date is required")
        LocalDate endDate

) {
}