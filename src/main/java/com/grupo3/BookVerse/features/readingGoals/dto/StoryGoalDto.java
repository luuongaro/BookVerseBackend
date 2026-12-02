package com.grupo3.BookVerse.features.readingGoals.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record StoryGoalDto(boolean eligible, Integer year, Integer target, long completed, long remaining, double percentage) {
    public record Request(@NotNull @Positive Integer target) { }
}
