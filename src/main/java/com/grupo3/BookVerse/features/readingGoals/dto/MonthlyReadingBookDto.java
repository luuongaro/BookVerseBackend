package com.grupo3.BookVerse.features.readingGoals.dto;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record MonthlyReadingBookDto(

        UUID idExternal,
        String title,
        Set<String> authors,
        String thumbnailUrl,
        LocalDateTime finishedAt

) {
}