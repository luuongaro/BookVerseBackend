package com.grupo3.BookVerse.features.readingGoals.service.impl;

import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.common.exception.ResourceNotFoundException;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeEntity;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeType;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingChallengeRequestDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingChallengeResponseDto;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingChallengeRepository;
import com.grupo3.BookVerse.features.readingGoals.service.ReadingChallengeService;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingCompletionEntity;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingCompletionRepository;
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
    private final ReadingCompletionRepository completionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<String> getAvailableThemes(ReadingChallengeType type) {
        var userId = getAuthenticatedUser().getIdExternal();
        var values = switch (type) {
            case BOOK_CATEGORY -> readingStatusRepository.findBookCategoriesForUser(userId).stream()
                    .flatMap(value -> generalizeCategories(value).stream()).toList();
            case STORY_GENRE -> readingStatusRepository.findStoryGenresForUser(userId);
            case BOOKVERSE_STORIES -> List.<String>of();
        };
        var unique = new java.util.TreeMap<String, String>();
        values.stream().filter(java.util.Objects::nonNull).map(String::strip).filter(value -> !value.isEmpty())
                .forEach(value -> unique.putIfAbsent(value.toLowerCase(Locale.ROOT), value));
        return List.copyOf(unique.values());
    }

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

        List<ReadingCompletionEntity> finishedReadings =
                completionRepository
                        .findVisibleCompletions(
                                user.getIdExternal(),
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

        long completed = countCompletedReadings(challenge,
                completionRepository.findVisibleCompletions(
                        challenge.getUser().getIdExternal(), startDate, endDate));

        return buildResponse(challenge, completed);
    }

    private long countCompletedReadings(
            ReadingChallengeEntity challenge,
            List<ReadingCompletionEntity> finishedReadings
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

    private static final java.util.Map<String, String> BOOK_GENRES =
            java.util.Map.ofEntries(
                java.util.Map.entry("fantasy", "Fantasía"),
                java.util.Map.entry("romance", "Romance"),
                java.util.Map.entry("science fiction", "Ciencia ficción"),
                java.util.Map.entry("fiction", "Ficción"),
                java.util.Map.entry("nonfiction", "No ficción"),
                java.util.Map.entry("classics", "Clásicos"),
                java.util.Map.entry("action & adventure", "Acción y aventura"),
                java.util.Map.entry("mystery & detective", "Misterio"),
                java.util.Map.entry("mystery", "Misterio"),
                java.util.Map.entry("thrillers", "Suspenso"),
                java.util.Map.entry("horror", "Terror"),
                java.util.Map.entry("historical", "Histórica"),
                java.util.Map.entry("poetry", "Poesía"),
                java.util.Map.entry("biography & autobiography", "Biografías"),
                java.util.Map.entry("comics & graphic novels", "Cómics y novelas gráficas"),
                java.util.Map.entry("self-help", "Desarrollo personal"),
                java.util.Map.entry("history", "Historia"),
                java.util.Map.entry("young adult fiction", "Ficción juvenil"),
                java.util.Map.entry("juvenile fiction", "Ficción infantil")
            );

    private static String genreKey(String value) {
        return java.text.Normalizer.normalize(
                value.strip().toLowerCase(Locale.ROOT),
                java.text.Normalizer.Form.NFD
        ).replaceAll("\\p{M}", "");
    }

    private java.util.Set<String> generalizeCategories(String categories) {
        var result = new java.util.TreeSet<String>(
                String.CASE_INSENSITIVE_ORDER);

        if (categories == null || categories.isBlank()) {
            return result;
        }

        for (String category : categories.split(",")) {
            boolean matched = false;

            for (String segment : category.split("/")) {
                String key = genreKey(segment);

                if (key.equals("fiction") ||
                    key.equals("general")) {
                    continue;
                }

                String genre = BOOK_GENRES.get(key);

                if (genre != null) {
                    result.add(genre);
                    matched = true;
                }
            }

            if (!matched) {
                String[] parts = category.split("/");
                String root = parts[0].strip();

                if (!root.isBlank() &&
                    !root.equalsIgnoreCase("General")) {
                    result.add(
                        BOOK_GENRES.getOrDefault(
                            genreKey(root), root));
                }
            }
        }

        return result;
    }

    private boolean matchesBookCategory(
            String categories, String theme) {

        if (categories == null || theme == null ||
            theme.isBlank()) {
            return false;
        }

        String key = genreKey(theme);

        boolean generalized = generalizeCategories(categories)
                .stream()
                .anyMatch(genre -> genreKey(genre).equals(key));

        if (generalized) {
            return true;
        }

        // Preserve compatibility with existing challenges.
        return genreKey(categories).contains(key);
    }

    private boolean matchesChallenge(
            ReadingChallengeEntity challenge,
            ReadingCompletionEntity readingStatus
    ) {
        return switch (challenge.getChallengeType()) {

            case BOOK_CATEGORY ->
                    readingStatus.getBook() != null
                            && matchesBookCategory(
                                readingStatus.getBook().getCategories(),
                                challenge.getTheme()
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
