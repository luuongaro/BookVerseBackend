package com.grupo3.BookVerse.features.readingGoals.service.impl;

import com.grupo3.BookVerse.common.exception.BadRequestException;
import com.grupo3.BookVerse.common.exception.DuplicateResourceException;
import com.grupo3.BookVerse.common.exception.ResourceNotFoundException;
import com.grupo3.BookVerse.features.readingGoals.dto.MonthlyReadingBookDto;
import org.springframework.data.domain.Pageable;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingGoalEntity;
import com.grupo3.BookVerse.features.readingGoals.dto.MonthlyReadingRecapDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingGoalRequestDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingGoalResponseDto;
import com.grupo3.BookVerse.features.readingGoals.repository.ReadingGoalRepository;
import com.grupo3.BookVerse.features.readingGoals.service.ReadingGoalService;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReadingGoalServiceImpl implements ReadingGoalService {

    private final ReadingGoalRepository readingGoalRepository;
    private final ReadingStatusRepository readingStatusRepository;

    @Override
    @Transactional
    public ReadingGoalResponseDto createGoal(
            ReadingGoalRequestDto requestDto
    ) {
        UserEntity user = getAuthenticatedUser();

        validateYear(requestDto.year());

        if (readingGoalRepository.existsByUserIdExternalAndYear(
                user.getIdExternal(),
                requestDto.year()
        )) {
            throw new DuplicateResourceException(
                    "A reading goal already exists for year: "
                            + requestDto.year()
            );
        }

        ReadingGoalEntity goal = ReadingGoalEntity.builder()
                .user(user)
                .year(requestDto.year())
                .targetBooks(requestDto.targetBooks())
                .build();

        ReadingGoalEntity saved =
                readingGoalRepository.save(goal);

        return buildResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReadingGoalResponseDto getGoalByYear(Integer year) {
        UserEntity user = getAuthenticatedUser();

        ReadingGoalEntity goal = findGoal(
                user,
                year
        );

        return buildResponse(goal);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadingGoalResponseDto> getMyGoals() {
        UserEntity user = getAuthenticatedUser();

        List<ReadingGoalEntity> goals =
                readingGoalRepository
                        .findByUserIdExternalOrderByYearDesc(
                                user.getIdExternal()
                        );

        Map<Integer, Long> completedByYear =
                readingStatusRepository
                        .countFinishedBooksByUserGroupedByYear(
                                user.getIdExternal(),
                                ReadingStatusEnum.FINISHED
                        )
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        row -> ((Number) row[0]).intValue(),
                                        row -> ((Number) row[1]).longValue()
                                )
                        );

        return goals.stream()
                .map(goal ->
                        buildResponse(
                                goal,
                                completedByYear.getOrDefault(
                                        goal.getYear(),
                                        0L
                                )
                        )
                )
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MonthlyReadingRecapDto getMonthlyRecap(
            Integer year,
            Integer month,
            Pageable pageable
    ) {
        UserEntity user = getAuthenticatedUser();

        validateYear(year);
        validateMonth(month);

        LocalDateTime startDate =
                LocalDate.of(year, month, 1)
                        .atStartOfDay();

        LocalDateTime endDate =
                startDate.plusMonths(1);

        var finishedReadings =
                readingStatusRepository
                        .findFinishedBooksByUserAndDateRange(
                                user.getIdExternal(),
                                ReadingStatusEnum.FINISHED,
                                startDate,
                                endDate,
                                pageable
                        );

        var books =
                finishedReadings.map(readingStatus -> {
                    var book = readingStatus.getBook();

                    return new MonthlyReadingBookDto(
                            book.getIdExternal(),
                            book.getTitle(),
                            book.getAuthors(),
                            book.getThumbnailUrl(),
                            readingStatus.getFinishedAt()
                    );
                });

        return new MonthlyReadingRecapDto(
                year,
                month,
                finishedReadings.getTotalElements(),
                books
        );
    }

    @Override
    @Transactional
    public ReadingGoalResponseDto updateGoal(
            Integer year,
            ReadingGoalRequestDto requestDto
    ) {
        UserEntity user = getAuthenticatedUser();

        if (!year.equals(requestDto.year())) {
            throw new BadRequestException(
                    "Goal year cannot be changed"
            );
        }

        validateYear(year);

        ReadingGoalEntity goal = findGoal(
                user,
                year
        );

        goal.setTargetBooks(requestDto.targetBooks());

        ReadingGoalEntity saved =
                readingGoalRepository.save(goal);

        return buildResponse(saved);
    }

    private ReadingGoalResponseDto buildResponse(
            ReadingGoalEntity goal
    ) {
        LocalDateTime startDate =
                LocalDate.of(goal.getYear(), 1, 1)
                        .atStartOfDay();

        LocalDateTime endDate =
                startDate.plusYears(1);

        long completed =
                readingStatusRepository
                        .countFinishedBooksByUserAndDateRange(
                                goal.getUser().getIdExternal(),
                                ReadingStatusEnum.FINISHED,
                                startDate,
                                endDate
                        );

        long remaining =
                Math.max(
                        goal.getTargetBooks() - completed,
                        0
                );

        double percentage =
                Math.min(
                        100.0,
                        completed * 100.0 / goal.getTargetBooks()
                );

        long expectedByToday =
                calculateExpectedByToday(
                        goal.getYear(),
                        goal.getTargetBooks()
                );

        long difference =
                completed - expectedByToday;

        return new ReadingGoalResponseDto(
                goal.getIdExternal(),
                goal.getYear(),
                goal.getTargetBooks(),
                completed,
                remaining,
                Math.round(percentage * 10.0) / 10.0,
                expectedByToday,
                difference
        );
    }

    private ReadingGoalResponseDto buildResponse(
            ReadingGoalEntity goal,
            long completed
    ) {
        long remaining =
                Math.max(
                        goal.getTargetBooks() - completed,
                        0
                );

        double percentage =
                Math.min(
                        100.0,
                        completed * 100.0 / goal.getTargetBooks()
                );

        long expectedByToday =
                calculateExpectedByToday(
                        goal.getYear(),
                        goal.getTargetBooks()
                );

        long difference =
                completed - expectedByToday;

        return new ReadingGoalResponseDto(
                goal.getIdExternal(),
                goal.getYear(),
                goal.getTargetBooks(),
                completed,
                remaining,
                Math.round(percentage * 10.0) / 10.0,
                expectedByToday,
                difference
        );
    }

    private long calculateExpectedByToday(
            Integer year,
            Integer targetBooks
    ) {
        LocalDate today = LocalDate.now();

        if (year > today.getYear()) {
            return 0;
        }

        if (year < today.getYear()) {
            return targetBooks;
        }

        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = start.plusYears(1);

        long daysInYear =
                ChronoUnit.DAYS.between(start, end);

        long elapsedDays =
                ChronoUnit.DAYS.between(start, today) + 1;

        double expected =
                targetBooks
                        * (elapsedDays / (double) daysInYear);

        return (long) Math.floor(expected);
    }

    private ReadingGoalEntity findGoal(
            UserEntity user,
            Integer year
    ) {
        return readingGoalRepository
                .findByUserIdExternalAndYear(
                        user.getIdExternal(),
                        year
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Reading goal not found for year: "
                                        + year
                        )
                );
    }

    private void validateYear(Integer year) {
        if (year == null || year < 2026 || year > 2100) {
            throw new BadRequestException(
                    "Reading goal year must be between 2026 and 2100"
            );
        }
    }

    private void validateMonth(Integer month) {
        if (month == null || month < 1 || month > 12) {
            throw new BadRequestException(
                    "Month must be between 1 and 12"
            );
        }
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