package com.grupo3.BookVerse.features.readingGoals.service;

import com.grupo3.BookVerse.features.readingGoals.dto.ReadingChallengeRequestDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingChallengeResponseDto;

import java.util.List;
import java.util.UUID;

public interface ReadingChallengeService {

    java.util.List<String> getAvailableThemes(com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeType type);

    ReadingChallengeResponseDto createChallenge(
            ReadingChallengeRequestDto requestDto
    );

    List<ReadingChallengeResponseDto> getMyChallenges();

    ReadingChallengeResponseDto getChallenge(
            UUID challengeId
    );

    void deleteChallenge(
            UUID challengeId
    );
}
