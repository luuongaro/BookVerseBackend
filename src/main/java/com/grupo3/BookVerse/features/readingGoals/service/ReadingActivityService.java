package com.grupo3.BookVerse.features.readingGoals.service;

import com.grupo3.BookVerse.features.readingGoals.dto.ReadingStreakResponseDto;
import com.grupo3.BookVerse.features.users.domain.UserEntity;

public interface ReadingActivityService {

    void recordActivity(UserEntity user);

    ReadingStreakResponseDto getMyStreak();
}