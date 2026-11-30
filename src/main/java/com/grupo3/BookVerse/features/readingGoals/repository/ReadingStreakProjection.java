package com.grupo3.BookVerse.features.readingGoals.repository;

import java.time.LocalDate;

public interface ReadingStreakProjection {

    Number getCurrentStreak();

    Number getLongestStreak();

    Number getTotalActiveDays();

    LocalDate getLastActivityDate();
}
