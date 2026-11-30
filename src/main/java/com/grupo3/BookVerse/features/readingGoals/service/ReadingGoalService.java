package com.grupo3.BookVerse.features.readingGoals.service;

import com.grupo3.BookVerse.features.readingGoals.dto.MonthlyReadingRecapDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingGoalRequestDto;
import com.grupo3.BookVerse.features.readingGoals.dto.ReadingGoalResponseDto;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface ReadingGoalService {

    ReadingGoalResponseDto createGoal(ReadingGoalRequestDto requestDto);

    ReadingGoalResponseDto getGoalByYear(Integer year);

    List<ReadingGoalResponseDto> getMyGoals();

    ReadingGoalResponseDto updateGoal(
            Integer year,
            ReadingGoalRequestDto requestDto
    );

    MonthlyReadingRecapDto getMonthlyRecap(
            Integer year,
            Integer month,
            Pageable pageable
    );

}