package com.grupo3.BookVerse.features.readingGoals.service.impl;

import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.common.exception.ResourceNotFoundException;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeEntity;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeType;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingChallengeRequestDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingChallengeResponseDto;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingChallengeRepository;
import com.grupo3.BookVerse.features.readingGoals.service.ReadingChallengeService;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEntity;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEnum;
import com.grupo3.BookVerse.features.status.repository.ReadingStatusRepository;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReadingChallengeServiceImpl
        implements ReadingChallengeService {

    private final ReadingChallengeRepository readingChallengeRepository;
    private final ReadingStatusRepository readingStatusRepository;

    @Override
    @Transactional
    public ReadingChallengeResponseDto createChallenge(
            ReadingChallengeRequestDto requestDto
    ) {
        validateRequest(requestDto);

        UserEntity user = getAuthenticatedUser();

        ReadingChallengeEntity challenge =
                ReadingChallengeEntity.builder()
                        .user(user)
                        .title(requestDto.title().strip())
                        .description(normalizeNullable(requestDto.description()))
                        .challengeType(requestDto.challengeType())
                        .target(requestDto.target())
                        .theme(normalizeTheme(
                                requestDto.challengeType(),
                                requestDto.theme()
                        ))
                        .startDate(requestDto.startDate())
                        .endDate(requestDto.endDate())
                        .build();

        ReadingChallengeEntity saved =
                readingChallengeRepository.save(challenge);

        return buildResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadingChallengeResponseDto> getMyChallenges() {
        UserEntity user = getAuthenticatedUser();

        List<ReadingChallengeEntity> challenges =
                readingChallengeRepository
                        .findByUserIdExternalOrderByStartDateDesc(
                                user.getIdExternal()
                        );

        if (challenges.isEmpty()) {
            return List.of();
        }

        LocalDate earliestStartDate =
                challenges.stream()
                        .map(ReadingChallengeEntity::getStartDate)
                        .min(LocalDate::compareTo)
                        .orElseThrow();

        LocalDate latestEndDate =
                challenges.stream()
                        .map(ReadingChallengeEntity::getEndDate)
                        .max(LocalDate::compareTo)
                        .orElseThrow();

        List<ReadingStatusEntity> finishedReadings =
                readingStatusRepository
                        .findFinishedReadingsByUserAndDateRange(
                                user.getIdExternal(),
                                ReadingStatusEnum.FINISHED,
                                earliestStartDate.atStartOfDay(),
                                latestEndDate.plusDays(1).atStartOfDay()
                        );

        return challenges.stream()
                .map(challenge ->
                        buildResponse(
                                challenge,
                                countCompletedReadings(
                                        challenge,
                                        finishedReadings
                                )
                        )
                )
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ReadingChallengeResponseDto getChallenge(
            UUID challengeId
    ) {
        UserEntity user = getAuthenticatedUser();

        return buildResponse(
                findChallenge(
                        challengeId,
                        user.getIdExternal()
                )
        );
    }

    @Override
    @Transactional
    public void deleteChallenge(UUID challengeId) {
        UserEntity user = getAuthenticatedUser();

        ReadingChallengeEntity challenge =
                findChallenge(
                        challengeId,
                        user.getIdExternal()
                );

        readingChallengeRepository.delete(challenge);
    }

    private ReadingChallengeResponseDto buildResponse(
            ReadingChallengeEntity challenge
    ) {
        LocalDateTime startDate =
                challenge.getStartDate()
                        .atStartOfDay();

        LocalDateTime endDate =
                challenge.getEndDate()
                        .plusDays(1)
                        .atStartOfDay();

        long completed =
                calculateCompleted(
                        challenge,
                        startDate,
                        endDate
                );

        long remaining =
                Math.max(
                        challenge.getTarget() - completed,
                        0
                );

        double percentage =
                Math.min(
                        100.0,
                        completed * 100.0
                                / challenge.getTarget()
                );

        return new ReadingChallengeResponseDto(
                challenge.getIdExternal(),
                challenge.getTitle(),
                challenge.getDescription(),
                challenge.getChallengeType(),
                challenge.getTarget(),
                challenge.getTheme(),
                challenge.getStartDate(),
                challenge.getEndDate(),
                completed,
                remaining,
                Math.round(percentage * 10.0) / 10.0,
                completed >= challenge.getTarget()
        );
    }

    private long calculateCompleted(
            ReadingChallengeEntity challenge,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {
        UUID userId =
                challenge.getUser().getIdExternal();

        return switch (challenge.getChallengeType()) {

            case BOOK_CATEGORY ->
                    readingStatusRepository
                            .countFinishedBooksByCategoryAndDateRange(
                                    userId,
                                    ReadingStatusEnum.FINISHED,
                                    challenge.getTheme(),
                                    startDate,
                                    endDate
                            );

            case STORY_GENRE ->
                    readingStatusRepository
                            .countFinishedStoriesByGenreAndDateRange(
                                    userId,
                                    ReadingStatusEnum.FINISHED,
                                    challenge.getTheme(),
                                    startDate,
                                    endDate
                            );

            case BOOKVERSE_STORIES ->
                    readingStatusRepository
                            .countFinishedStoriesByDateRange(
                                    userId,
                                    ReadingStatusEnum.FINISHED,
                                    startDate,
                                    endDate
                            );
        };
    }

    private long countCompletedReadings(
            ReadingChallengeEntity challenge,
            List<ReadingStatusEntity> finishedReadings
    ) {
        return finishedReadings.stream()
                .filter(readingStatus ->
                        readingStatus.getFinishedAt() != null
                                && !readingStatus.getFinishedAt()
                                .toLocalDate()
                                .isBefore(challenge.getStartDate())
                                && !readingStatus.getFinishedAt()
                                .toLocalDate()
                                .isAfter(challenge.getEndDate())
                )
                .filter(readingStatus ->
                        matchesChallenge(
                                challenge,
                                readingStatus
                        )
                )
                .count();
    }
    private boolean matchesChallenge(
            ReadingChallengeEntity challenge,
            ReadingStatusEntity readingStatus
    ) {
        return switch (challenge.getChallengeType()) {

            case BOOK_CATEGORY ->
                    readingStatus.getBook() != null
                            && readingStatus.getBook().getCategories() != null
                            && readingStatus.getBook()
                            .getCategories()
                            .toLowerCase(Locale.ROOT)
                            .contains(
                                    challenge.getTheme()
                                            .toLowerCase(Locale.ROOT)
                            );

            case STORY_GENRE ->
                    readingStatus.getStory() != null
                            && readingStatus.getStory().getGenre() != null
                            && readingStatus.getStory()
                            .getGenre()
                            .equalsIgnoreCase(
                                    challenge.getTheme()
                            );

            case BOOKVERSE_STORIES ->
                    readingStatus.getStory() != null;
        };
    }
    private ReadingChallengeResponseDto buildResponse(
            ReadingChallengeEntity challenge,
            long completed
    ) {
        long remaining =
                Math.max(
                        challenge.getTarget() - completed,
                        0
                );

        double percentage =
                Math.min(
                        100.0,
                        completed * 100.0
                                / challenge.getTarget()
                );

        return new ReadingChallengeResponseDto(
                challenge.getIdExternal(),
                challenge.getTitle(),
                challenge.getDescription(),
                challenge.getChallengeType(),
                challenge.getTarget(),
                challenge.getTheme(),
                challenge.getStartDate(),
                challenge.getEndDate(),
                completed,
                remaining,
                Math.round(percentage * 10.0) / 10.0,
                completed >= challenge.getTarget()
        );
    }

    private void validateRequest(
            ReadingChallengeRequestDto requestDto
    ) {
        if (requestDto.endDate()
                .isBefore(requestDto.startDate())) {
            throw new BadRequestException(
                    "Challenge end date cannot be before start date"
            );
        }

        boolean requiresTheme =
                requestDto.challengeType()
                        == ReadingChallengeType.BOOK_CATEGORY
                        || requestDto.challengeType()
                        == ReadingChallengeType.STORY_GENRE;

        if (requiresTheme
                && (requestDto.theme() == null
                || requestDto.theme().isBlank())) {
            throw new BadRequestException(
                    "Challenge theme is required for this challenge type"
            );
        }

        if (requestDto.challengeType()
                == ReadingChallengeType.BOOKVERSE_STORIES
                && requestDto.theme() != null
                && !requestDto.theme().isBlank()) {
            throw new BadRequestException(
                    "BOOKVERSE_STORIES challenge cannot define a theme"
            );
        }
    }

    private String normalizeTheme(
            ReadingChallengeType challengeType,
            String theme
    ) {
        if (challengeType
                == ReadingChallengeType.BOOKVERSE_STORIES) {
            return null;
        }

        return theme.strip();
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }

    private ReadingChallengeEntity findChallenge(
            UUID challengeId,
            UUID userId
    ) {
        return readingChallengeRepository
                .findByIdExternalAndUserIdExternal(
                        challengeId,
                        userId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Reading challenge not found"
                        )
                );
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