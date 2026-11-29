package com.grupo3.BookVerse.features.library;

import com.grupo3.BookVerse.features.chapters.repository.ChapterRepository;
import com.grupo3.BookVerse.features.status.mappers.ReadingStatusMapper;
import com.grupo3.BookVerse.features.status.repository.ReadingStatusRepository;
import com.grupo3.BookVerse.features.stories.domain.StoryAccessType;
import com.grupo3.BookVerse.features.subscriptions.domain.SubscriptionType;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import com.grupo3.BookVerse.features.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PersonalShelfService {
    private final ReadingStatusRepository readings;
    private final ReadingStatusMapper mapper;
    private final ChapterRepository chapters;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public PersonalShelfDto getShelf() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserEntity principal)) throw new AccessDeniedException("Authenticated user required");
        var user = users.findByIdWithSubscription(principal.getId()).orElseThrow(() -> new AccessDeniedException("Authenticated user not found"));
        var records = readings.findShelfByUserId(user.getId());
        var storyIds = records.stream().filter(r -> r.getStory() != null).map(r -> r.getStory().getId()).distinct().toList();
        Map<Long, Long> counts = storyIds.isEmpty() ? Map.of() : chapters.countPublishedByStoryIds(storyIds).stream()
                .collect(Collectors.toMap(ChapterRepository.StoryChapterCount::getStoryId, ChapterRepository.StoryChapterCount::getChapterCount));
        boolean premium = user.getSubscription() != null && user.getSubscription().getType() == SubscriptionType.PREMIUM;
        boolean staff = user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_MODERATOR"));
        var books = new ArrayList<PersonalShelfDto.BookEntry>();
        var stories = new ArrayList<PersonalShelfDto.StoryEntry>();
        int unavailable = 0, restricted = 0;
        for (var reading : records) {
            var book = reading.getBook();
            var story = reading.getStory();
            if ((book == null) == (story == null)) continue;
            if (book != null) {
                if (!Boolean.FALSE.equals(book.getDeleted())) { unavailable++; continue; }
                books.add(new PersonalShelfDto.BookEntry(new PersonalShelfDto.BookSummary(book.getIdExternal(), book.getTitle(), Set.copyOf(book.getAuthors())), mapper.toResponseDto(reading)));
            } else {
                if (story.isDeleted()) { unavailable++; continue; }
                boolean own = story.getAuthor() != null && Objects.equals(story.getAuthor().getId(), user.getId());
                if (story.getAccessType() == StoryAccessType.PREMIUM && !premium && !staff && !own) { restricted++; continue; }
                stories.add(new PersonalShelfDto.StoryEntry(new PersonalShelfDto.StorySummary(story.getIdExternal(), story.getTitle(), Math.toIntExact(counts.getOrDefault(story.getId(), 0L))), mapper.toResponseDto(reading)));
            }
        }
        return new PersonalShelfDto(books, stories, unavailable, restricted);
    }
}
