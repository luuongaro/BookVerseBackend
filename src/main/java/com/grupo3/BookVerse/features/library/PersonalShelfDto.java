package com.grupo3.BookVerse.features.library;

import com.grupo3.BookVerse.features.status.dto.ReadingStatusResponseDto;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record PersonalShelfDto(List<BookEntry> entries, List<StoryEntry> stories,
                               int unavailableCount, int restrictedCount) {
    public record BookSummary(UUID idExternal, String title, Set<String> authors) {}
    public record StorySummary(UUID idExternal, String title, int publishedChaptersCount) {}
    public record BookEntry(BookSummary book, ReadingStatusResponseDto reading) {}
    public record StoryEntry(StorySummary story, ReadingStatusResponseDto reading) {}
}
