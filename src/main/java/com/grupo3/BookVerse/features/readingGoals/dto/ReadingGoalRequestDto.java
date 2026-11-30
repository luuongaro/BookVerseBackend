package com.grupo3.BookVerse.features.readingGoals.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReadingGoalRequestDto(

        @NotNull(message = "Year is required")
        @Min(value = 2026, message = "Year must be 2026 or later")
        @Max(value = 2100, message = "Year must be 2100 or earlier")
        Integer year,

        @NotNull(message = "Target books is required")
        @Positive(message = "Target books must be greater than 0")
        Integer targetBooks

) {
}