package com.grupo3.BookVerse.features.readingGoals.dto;

import com.grupo3.BookVerse.features.books.dto.BookResponseDto;

import java.util.List;

public record MonthlyReadingRecapDto(

        Integer year,
        Integer month,
        long completedBooks,
        List<BookResponseDto> books

) {
}