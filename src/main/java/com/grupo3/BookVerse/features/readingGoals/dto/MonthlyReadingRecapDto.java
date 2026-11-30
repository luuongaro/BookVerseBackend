package com.grupo3.BookVerse.features.readingGoals.dto;

import org.springframework.data.domain.Page;

public record MonthlyReadingRecapDto(

        Integer year,
        Integer month,
        long completedBooks,
        Page<MonthlyReadingBookDto> books

) {
}