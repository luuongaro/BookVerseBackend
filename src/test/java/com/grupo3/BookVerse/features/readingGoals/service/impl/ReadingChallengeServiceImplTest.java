package com.grupo3.BookVerse.features.readingGoals.service.impl;

import com.grupo3.BookVerse.features.books.domain.BookEntity;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeEntity;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingChallengeType;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingChallengeRepository;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingCompletionEntity;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingCompletionRepository;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEnum;
import com.grupo3.BookVerse.features.status.repository.ReadingStatusRepository;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReadingChallengeServiceImplTest {
    @Mock ReadingChallengeRepository challenges;
    @Mock ReadingStatusRepository readings;
    @Mock ReadingCompletionRepository completions;
    @InjectMocks ReadingChallengeServiceImpl service;
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void categoriesComeFromTheAuthenticatedUsersLibrary() {
        var user = UserEntity.builder().idExternal(UUID.randomUUID()).build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        when(readings.findBookCategoriesForUser(user.getIdExternal()))
                .thenReturn(List.of("Fiction / Fantasy, Romance", "romance", "  Mystery  "));
        assertEquals(List.of("Fantasía", "Misterio", "Romance"), service.getAvailableThemes(ReadingChallengeType.BOOK_CATEGORY));
    }


    @Test
    void generalizesGoogleBooksCategoriesWithoutDuplicates() {
        var user = UserEntity.builder()
                .idExternal(UUID.randomUUID()).build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null));

        when(readings.findBookCategoriesForUser(user.getIdExternal()))
                .thenReturn(List.of(
                    "Fiction / Fantasy / Epic",
                    "Fiction / Fantasy / Urban",
                    "Fiction / Fantasy / Romance",
                    "Fiction / Romance / Fantasy",
                    "Fiction / Romance / Contemporary",
                    "Fiction / Classics",
                    "Fiction / Science Fiction / General"
                ));

        assertEquals(
                List.of("Ciencia ficción", "Clásicos", "Fantasía", "Romance"),
                service.getAvailableThemes(ReadingChallengeType.BOOK_CATEGORY)
        );
    }

    @Test
    void preservesBookVerseStoryGenres() {
        var user = UserEntity.builder()
                .idExternal(UUID.randomUUID()).build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null));

        when(readings.findStoryGenresForUser(user.getIdExternal()))
                .thenReturn(List.of("Fantasía", "Romance", "Terror"));

        assertEquals(
                List.of("Fantasía", "Romance", "Terror"),
                service.getAvailableThemes(ReadingChallengeType.STORY_GENRE)
        );
    }

    @Test void listAndDetailCountTheSameMatchingFinishedBooksInTheDateRange() {
        var user = UserEntity.builder().idExternal(UUID.randomUUID()).build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        var start = LocalDate.of(2026, 1, 1); var end = LocalDate.of(2026, 12, 31);
        var challenge = ReadingChallengeEntity.builder().idExternal(UUID.randomUUID()).user(user).title("Fantasy")
                .challengeType(ReadingChallengeType.BOOK_CATEGORY).theme("fantasy").target(2).startDate(start).endDate(end).build();
        var reading = ReadingCompletionEntity.builder().book(BookEntity.builder().categories("Fiction / Fantasy").build())
                .finishedAt(start.plusDays(3).atStartOfDay()).build();
        var other = ReadingCompletionEntity.builder().book(BookEntity.builder().categories("Romance").build())
                .finishedAt(start.plusDays(3).atStartOfDay()).build();
        when(challenges.findByUserIdExternalOrderByStartDateDesc(user.getIdExternal())).thenReturn(List.of(challenge));
        when(challenges.findByIdExternalAndUserIdExternal(challenge.getIdExternal(), user.getIdExternal())).thenReturn(Optional.of(challenge));
        when(completions.findVisibleCompletions(user.getIdExternal(),
                start.atStartOfDay(), end.plusDays(1).atStartOfDay())).thenReturn(List.of(reading, other));
        var list = service.getMyChallenges().getFirst();
        var detail = service.getChallenge(challenge.getIdExternal());
        assertEquals(1, list.completed());
        assertEquals(list.completed(), detail.completed());
        assertEquals(50.0, detail.percentage());
    }

    @Test void countsEnglishBookCategoriesForSpanishChallenge() {
        var user = UserEntity.builder().idExternal(UUID.randomUUID()).build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        var start = LocalDate.of(2026, 1, 1); var end = LocalDate.of(2026, 12, 31);
        var challenge = ReadingChallengeEntity.builder().idExternal(UUID.randomUUID()).user(user).title("Fantasy")
                .challengeType(ReadingChallengeType.BOOK_CATEGORY).theme("Fantasía").target(2).startDate(start).endDate(end).build();
        var reading = ReadingCompletionEntity.builder().book(BookEntity.builder().categories("Fiction / Fantasy").build())
                .finishedAt(start.plusDays(3).atStartOfDay()).build();
        var other = ReadingCompletionEntity.builder().book(BookEntity.builder().categories("Romance").build())
                .finishedAt(start.plusDays(3).atStartOfDay()).build();
        when(challenges.findByUserIdExternalOrderByStartDateDesc(user.getIdExternal())).thenReturn(List.of(challenge));
        when(challenges.findByIdExternalAndUserIdExternal(challenge.getIdExternal(), user.getIdExternal())).thenReturn(Optional.of(challenge));
        when(completions.findVisibleCompletions(user.getIdExternal(),
                start.atStartOfDay(), end.plusDays(1).atStartOfDay())).thenReturn(List.of(reading, other));
        var list = service.getMyChallenges().getFirst();
        var detail = service.getChallenge(challenge.getIdExternal());
        assertEquals(1, list.completed());
        assertEquals(list.completed(), detail.completed());
        assertEquals(50.0, detail.percentage());
    }
}
