package com.grupo3.BookVerse.features.readingGoals.service.impl;

import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.features.books.domain.BookEntity;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingGoalEntity;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingGoalRepository;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEntity;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEnum;
import com.grupo3.BookVerse.features.status.repository.ReadingStatusRepository;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReadingGoalServiceImplTest {

    @Mock
    private ReadingGoalRepository readingGoalRepository;

    @Mock
    private ReadingStatusRepository readingStatusRepository;

    @InjectMocks
    private ReadingGoalServiceImpl readingGoalService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void annualGoalSubtractsCompletedBooksAndMatchesTheList() {
        UUID userId = UUID.randomUUID();
        UserEntity user = UserEntity.builder().idExternal(userId).build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        ReadingGoalEntity goal = ReadingGoalEntity.builder().user(user).year(2026).targetBooks(20).build();
        when(readingGoalRepository.findByUserIdExternalAndYear(userId, 2026)).thenReturn(java.util.Optional.of(goal));
        when(readingGoalRepository.findByUserIdExternalOrderByYearDesc(userId)).thenReturn(List.of(goal));
        when(readingStatusRepository.countFinishedBooksByUserAndDateRange(userId, ReadingStatusEnum.FINISHED,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0))).thenReturn(2L);
        when(readingStatusRepository.countFinishedBooksByUserGroupedByYear(userId, ReadingStatusEnum.FINISHED))
                .thenReturn(java.util.Collections.singletonList(new Object[]{2026, 2L}));
        var detail = readingGoalService.getGoalByYear(2026);
        var list = readingGoalService.getMyGoals().getFirst();
        assertEquals(2, detail.completedBooks());
        assertEquals(18, detail.remainingBooks());
        assertEquals(10.0, detail.percentage());
        assertEquals(detail, list);
    }

    @Test
    void goalNeverShowsNegativeRemainingWhenExceeded() {
        UUID userId = UUID.randomUUID();
        UserEntity user = UserEntity.builder().idExternal(userId).build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        ReadingGoalEntity goal = ReadingGoalEntity.builder().user(user).year(2026).targetBooks(2).build();
        when(readingGoalRepository.findByUserIdExternalAndYear(userId, 2026)).thenReturn(java.util.Optional.of(goal));
        when(readingStatusRepository.countFinishedBooksByUserAndDateRange(userId, ReadingStatusEnum.FINISHED,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0))).thenReturn(3L);
        var result = readingGoalService.getGoalByYear(2026);
        assertEquals(3, result.completedBooks());
        assertEquals(0, result.remainingBooks());
        assertEquals(100.0, result.percentage());
    }

    @Test
    void getMonthlyRecap_shouldReturnPaginatedFinishedBooksForSelectedMonth() {
        UUID userId = UUID.randomUUID();
        UUID bookId = UUID.randomUUID();

        UserEntity user = UserEntity.builder()
                .idExternal(userId)
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        user,
                        null
                )
        );

        BookEntity book = BookEntity.builder()
                .idExternal(bookId)
                .title("Test Book")
                .authors(Set.of("Test Author"))
                .thumbnailUrl("https://example.com/cover.jpg")
                .build();

        LocalDateTime finishedAt =
                LocalDateTime.of(
                        2026,
                        12,
                        15,
                        18,
                        30
                );

        ReadingStatusEntity readingStatus =
                ReadingStatusEntity.builder()
                        .book(book)
                        .status(ReadingStatusEnum.FINISHED)
                        .finishedAt(finishedAt)
                        .build();

        PageRequest pageable = PageRequest.of(0, 12);

        when(
                readingStatusRepository
                        .findFinishedBooksByUserAndDateRange(
                                userId,
                                ReadingStatusEnum.FINISHED,
                                LocalDateTime.of(
                                        2026,
                                        12,
                                        1,
                                        0,
                                        0
                                ),
                                LocalDateTime.of(
                                        2027,
                                        1,
                                        1,
                                        0,
                                        0
                                ),
                                pageable
                        )
        ).thenReturn(
                new PageImpl<>(
                        List.of(readingStatus),
                        pageable,
                        15
                )
        );

        var result =
                readingGoalService.getMonthlyRecap(
                        2026,
                        12,
                        pageable
                );

        assertEquals(2026, result.year());
        assertEquals(12, result.month());

        assertEquals(
                15,
                result.completedBooks()
        );

        assertEquals(
                15,
                result.books().getTotalElements()
        );

        assertEquals(
                2,
                result.books().getTotalPages()
        );

        assertEquals(
                1,
                result.books().getContent().size()
        );

        var resultBook =
                result.books().getContent().getFirst();

        assertEquals(
                bookId,
                resultBook.idExternal()
        );

        assertEquals(
                "Test Book",
                resultBook.title()
        );

        assertEquals(
                Set.of("Test Author"),
                resultBook.authors()
        );

        assertEquals(
                "https://example.com/cover.jpg",
                resultBook.thumbnailUrl()
        );

        assertEquals(
                finishedAt,
                resultBook.finishedAt()
        );

        verify(readingStatusRepository)
                .findFinishedBooksByUserAndDateRange(
                        userId,
                        ReadingStatusEnum.FINISHED,
                        LocalDateTime.of(
                                2026,
                                12,
                                1,
                                0,
                                0
                        ),
                        LocalDateTime.of(
                                2027,
                                1,
                                1,
                                0,
                                0
                        ),
                        pageable
                );
    }

    @Test
    void getMonthlyRecap_shouldThrow_whenMonthIsInvalid() {
        UserEntity user = UserEntity.builder()
                .idExternal(UUID.randomUUID())
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        user,
                        null
                )
        );

        PageRequest pageable = PageRequest.of(0, 12);

        assertThrows(
                BadRequestException.class,
                () -> readingGoalService.getMonthlyRecap(
                        2026,
                        13,
                        pageable
                )
        );

        verifyNoInteractions(readingStatusRepository);
    }
}