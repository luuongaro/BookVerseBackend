package com.grupo3.BookVerse.features.users;

import com.grupo3.BookVerse.common.exception.ResourceNotFoundException;
import com.grupo3.BookVerse.features.books.domain.BookEntity;
import com.grupo3.BookVerse.features.books.mapper.BookMapper;
import com.grupo3.BookVerse.features.books.repository.BookRepository;
import com.grupo3.BookVerse.features.chapters.domain.ChapterEntity;
import com.grupo3.BookVerse.features.chapters.repository.ChapterRepository;
import com.grupo3.BookVerse.features.library.PersonalShelfService;
import com.grupo3.BookVerse.features.status.mappers.ReadingStatusMapper;
import org.mapstruct.factory.Mappers;
import com.grupo3.BookVerse.features.groups.groupMember.domain.*;
import com.grupo3.BookVerse.features.groups.groupMember.repository.GroupMemberRepository;
import com.grupo3.BookVerse.features.groups.readingGroups.domain.ReadingGroupEntity;
import com.grupo3.BookVerse.features.reviews.services.ReviewService;
import com.grupo3.BookVerse.features.status.domain.*;
import com.grupo3.BookVerse.features.status.repository.ReadingStatusRepository;
import com.grupo3.BookVerse.features.stories.domain.StoryEntity;
import com.grupo3.BookVerse.features.stories.repository.StoryRepository;
import com.grupo3.BookVerse.features.subscriptions.domain.*;
import com.grupo3.BookVerse.features.users.domain.*;
import com.grupo3.BookVerse.features.users.dto.ProfileAppearanceRequestDto;
import com.grupo3.BookVerse.features.users.repository.*;
import com.grupo3.BookVerse.features.users.service.UserProfileExtrasService;
import jakarta.persistence.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import javax.sql.DataSource;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@SpringJUnitConfig(ProfileExtrasRepositoryTest.Config.class)
@Transactional
class ProfileExtrasRepositoryTest {
    @PersistenceContext EntityManager em;
    @Autowired UserRepository users;
    @Autowired StoryRepository stories;
    @Autowired ReadingStatusRepository statuses;
    @Autowired ChapterRepository chapters;
    @Autowired GroupMemberRepository members;
    @Autowired ProfileAppearanceRepository appearances;
    @Autowired FavoriteStoryRepository favorites;
    @Autowired FavoriteBookRepository favoriteBooks;
    @Autowired BookRepository books;
    UserProfileExtrasService service;
    UserEntity reader;
    UserEntity other;
    List<StoryEntity> works;

    @BeforeEach void setup() {
        var plan = SubscriptionEntity.builder().type(SubscriptionType.FREE).maxStoriesPublished(10).maxActiveStoriesReading(3).build();
        em.persist(plan);
        reader = UserEntity.builder().username("reader").email("reader@example.test").passwordHash("test-only").subscription(plan).build();
        other = UserEntity.builder().username("other").email("other@example.test").passwordHash("test-only").subscription(plan).build();
        em.persist(reader); em.persist(other);
        authenticate(reader);
        works = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            var story = StoryEntity.builder().title("Story " + i).description("Description").author(reader).build();
            em.persist(story); works.add(story);
        }
        service = new UserProfileExtrasService(
                users,
                stories,
                statuses,
                members,
                appearances,
                favorites,
                mock(ReviewService.class),
                favoriteBooks,
                mock(BookMapper.class),
                books
        );
    }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    void authenticate(UserEntity user) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    @Test void aggregatesBooksStoriesRereadingAndOnlyActiveGroups() {
        var book = BookEntity.builder().googleBookId("test-book").title("Book").build(); em.persist(book);
        em.persist(ReadingStatusEntity.builder().user(reader).book(book).status(ReadingStatusEnum.WANT_TO_READ).build());
        var values = List.of(ReadingStatusEnum.WANT_TO_READ, ReadingStatusEnum.IN_PROGRESS, ReadingStatusEnum.RE_READING, ReadingStatusEnum.FINISHED, ReadingStatusEnum.ABANDONED);
        for (int i = 0; i < values.size(); i++) em.persist(ReadingStatusEntity.builder().user(reader).story(works.get(i)).status(values.get(i)).build());
        em.persist(ReadingStatusEntity.builder().user(other).story(works.getFirst()).status(ReadingStatusEnum.FINISHED).build());
        for (int i = 0; i < 3; i++) {
            var group = ReadingGroupEntity.builder()
                    .name("Group " + i)
                    .createdBy(reader)
                    .isActive(i != 1)
                    .build();

            em.persist(group);

            em.persist(GroupMemberEntity.builder()
                    .group(group)
                    .user(reader)
                    .memberType(GroupMemberType.MEMBER)
                    .status(
                            i == 2
                                    ? GroupMemberStatus.LEFT
                                    : GroupMemberStatus.ACTIVE
                    )
                    .build());
        }
        var activity = service.activity(reader.getIdExternal());
        assertEquals(2, activity.wantToRead()); assertEquals(2, activity.inProgress());
        assertEquals(1, activity.finished()); assertEquals(8, activity.createdStories()); assertEquals(1, activity.activeGroups());
    }

    @Test void personalShelfReturnsOnlyOwnSummariesAndPreservesProgressAndAccessRules() {
        var book = BookEntity.builder().googleBookId("shelf-book").title("Libro").authors(new HashSet<>(Set.of("Autora"))).build();
        em.persist(book);
        var deletedBook = BookEntity.builder().googleBookId("deleted-book").title("No disponible").build();
        em.persist(deletedBook); deletedBook.setDeleted(true);
        var visible = works.get(0);
        var restricted = works.get(1); restricted.setAuthor(other); restricted.setAccessType(com.grupo3.BookVerse.features.stories.domain.StoryAccessType.PREMIUM);
        var removed = works.get(2); removed.setDeleted(true);
        em.persist(ChapterEntity.builder().story(visible).chapterNumber(1).title("Publicado").content("Texto").published(true).build());
        em.persist(ChapterEntity.builder().story(visible).chapterNumber(2).title("Borrador").content("Texto").published(false).build());
        var reading = ReadingStatusEntity.builder().user(reader).book(book).status(ReadingStatusEnum.IN_PROGRESS).progressType(ProgressType.PERCENTAGE).progressValue(42).shelfPosition(3).build();
        em.persist(reading);
        em.persist(ReadingStatusEntity.builder().user(reader).book(deletedBook).status(ReadingStatusEnum.FINISHED).build());
        em.persist(ReadingStatusEntity.builder().user(reader).story(visible).status(ReadingStatusEnum.RE_READING).progressType(ProgressType.CHAPTER).progressValue(1).build());
        em.persist(ReadingStatusEntity.builder().user(reader).story(restricted).status(ReadingStatusEnum.WANT_TO_READ).build());
        em.persist(ReadingStatusEntity.builder().user(reader).story(removed).status(ReadingStatusEnum.ABANDONED).build());
        var otherBook = BookEntity.builder().googleBookId("other-book").title("Lectura privada ajena").build(); em.persist(otherBook);
        em.persist(ReadingStatusEntity.builder().user(other).book(otherBook).status(ReadingStatusEnum.IN_PROGRESS).build());
        em.flush(); em.clear();
        authenticate(reader);
        var shelfService = new PersonalShelfService(statuses, Mappers.getMapper(ReadingStatusMapper.class), chapters, users);
        var shelf = shelfService.getShelf();
        assertEquals(1, shelf.entries().size()); assertEquals("Libro", shelf.entries().getFirst().book().title());
        assertEquals(Set.of("Autora"), shelf.entries().getFirst().book().authors());
        assertEquals(42, shelf.entries().getFirst().reading().getProgressValue());
        assertEquals(3, shelf.entries().getFirst().reading().getShelfPosition());
        assertEquals(1, shelf.stories().size()); assertEquals(1, shelf.stories().getFirst().story().publishedChaptersCount());
        assertEquals(ReadingStatusEnum.RE_READING, shelf.stories().getFirst().reading().getStatus());
        assertEquals(2, shelf.unavailableCount()); // deleted book and story are both inaccessible
        assertEquals(1, shelf.restrictedCount());
        SecurityContextHolder.clearContext();
        assertThrows(AccessDeniedException.class, shelfService::getShelf);
    }

    @Test void personalShelfAllowsPremiumForOwnerSubscriberAndModerator() {
        var premiumStory = works.get(0);
        premiumStory.setAccessType(com.grupo3.BookVerse.features.stories.domain.StoryAccessType.PREMIUM);
        premiumStory.setAuthor(other);
        em.persist(ReadingStatusEntity.builder().user(reader).story(premiumStory).status(ReadingStatusEnum.WANT_TO_READ).build());
        var shelfService = new PersonalShelfService(statuses, Mappers.getMapper(ReadingStatusMapper.class), chapters, users);
        authenticate(reader);
        assertEquals(1, shelfService.getShelf().restrictedCount());
        var premium = SubscriptionEntity.builder().type(SubscriptionType.PREMIUM).maxStoriesPublished(10).maxActiveStoriesReading(10).build();
        em.persist(premium); reader.setSubscription(premium); em.flush();
        assertEquals(1, shelfService.getShelf().stories().size());
        reader.setSubscription(other.getSubscription());
        var moderator = com.grupo3.BookVerse.features.roles.domain.RoleEntity.builder().name("ROLE_MODERATOR").build();
        em.persist(moderator); reader.getRoles().add(moderator); em.flush();
        assertEquals(1, shelfService.getShelf().stories().size());
        reader.getRoles().clear(); premiumStory.setAuthor(reader); em.flush();
        assertEquals(1, shelfService.getShelf().stories().size());
    }

    @Test void personalShelfHandlesEmptyLibrary() {
        authenticate(reader);
        var shelf = new PersonalShelfService(statuses, Mappers.getMapper(ReadingStatusMapper.class), chapters, users).getShelf();
        assertTrue(shelf.entries().isEmpty()); assertTrue(shelf.stories().isEmpty());
        assertEquals(0, shelf.restrictedCount()); assertEquals(0, shelf.unavailableCount());
    }

    @Test void personalShelfLoadsManyWorksWithBoundedDatabaseQueries() {
        for (int i = 0; i < 8; i++) {
            var book = BookEntity.builder().googleBookId("bulk-" + i).title("Book " + i)
                    .authors(new HashSet<>(Set.of("Author " + i))).build();
            em.persist(book);
            em.persist(ReadingStatusEntity.builder().user(reader).book(book).status(ReadingStatusEnum.IN_PROGRESS).build());
            em.persist(ReadingStatusEntity.builder().user(reader).story(works.get(i)).status(ReadingStatusEnum.WANT_TO_READ).build());
        }
        em.flush(); em.clear();
        authenticate(reader);
        var statistics = em.getEntityManagerFactory().unwrap(org.hibernate.SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        var shelf = new PersonalShelfService(statuses, Mappers.getMapper(ReadingStatusMapper.class), chapters, users).getShelf();
        assertEquals(8, shelf.entries().size());
        assertEquals(8, shelf.stories().size());
        assertTrue(statistics.getPrepareStatementCount() <= 5,
                "La cantidad de consultas no debe crecer por cada obra: " + statistics.getPrepareStatementCount());
        statistics.setStatisticsEnabled(false);
    }

    @Test void publicLibraryShowsOnlyVisibleWorksAndGroupsRereadingWithInProgress() {
        var book = BookEntity.builder().googleBookId("public-book").title("Public book").build(); em.persist(book);
        em.persist(ReadingStatusEntity.builder().user(reader).book(book).status(ReadingStatusEnum.IN_PROGRESS).build());
        for (int i = 0; i < 5; i++) {
            var chapter = ChapterEntity.builder().story(works.get(i)).chapterNumber(1).title("Chapter")
                    .content("Text").published(i != 2).build();
            em.persist(chapter);
            em.persist(ReadingStatusEntity.builder().user(reader).story(works.get(i))
                    .status(i == 4 ? ReadingStatusEnum.ABANDONED : ReadingStatusEnum.RE_READING).build());
        }
        works.get(1).setHidden(true);
        works.get(3).setModerationRemoved(true);
        em.persist(ReadingStatusEntity.builder().user(other).story(works.get(0)).status(ReadingStatusEnum.IN_PROGRESS).build());
        var page = service.publicLibrary(reader.getIdExternal(), "IN_PROGRESS", PageRequest.of(0, 24));
        assertEquals(2, page.getTotalElements());
        assertTrue(page.getContent().stream().anyMatch(item -> item.title().equals("Public book")));
        assertTrue(page.getContent().stream().anyMatch(item -> item.title().equals("Story 0")));
        assertTrue(service.publicLibrary(reader.getIdExternal(), "FINISHED", PageRequest.of(0, 24)).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.publicLibrary(reader.getIdExternal(), "ABANDONED", PageRequest.of(0, 24)));
    }

    @Test void onlyVisibleStoriesWithANondeletedPublishedChapterAllowProfileTips() {
        assertNull(service.activity(reader.getIdExternal()).tipStoryId());
        for (int i = 0; i < 4; i++) {
            var chapter = ChapterEntity.builder().story(works.get(i)).chapterNumber(1).title("Chapter")
                    .content("Content").published(i != 0).build();
            em.persist(chapter);
            if (i == 1) works.get(i).setHidden(true);
            if (i == 2) works.get(i).setDeleted(true);
            if (i == 3) chapter.setDeleted(true);
        }
        assertNull(service.activity(reader.getIdExternal()).tipStoryId());
        var otherChapter = ChapterEntity.builder().story(works.get(5)).chapterNumber(1).title("Other")
                .content("Content").published(true).build();
        works.get(5).setAuthor(other); em.persist(otherChapter);
        assertNull(service.activity(reader.getIdExternal()).tipStoryId());
        var published = ChapterEntity.builder().story(works.get(4)).chapterNumber(1).title("Published")
                .content("Content").published(true).build();
        em.persist(published);
        assertEquals(works.get(4).getIdExternal(), service.activity(reader.getIdExternal()).tipStoryId());
    }

    @Test void persistsCoverAndAvatarIndependentlyAndNeverChangesAnotherUser() {
        assertFalse(service.appearance(reader.getIdExternal()).configured());
        service.updateAppearance(new ProfileAppearanceRequestDto(4, null));
        service.updateAppearance(new ProfileAppearanceRequestDto(null, 3));
        em.flush(); em.clear();
        var saved = service.appearance(reader.getIdExternal());
        assertEquals(4, saved.coverIndex()); assertEquals(3, saved.avatarIndex()); assertTrue(saved.configured());
        assertFalse(service.appearance(other.getIdExternal()).configured());
        assertEquals(0, service.appearance(other.getIdExternal()).avatarIndex());
    }

    @Test void favoritesAreIdempotentAndRemovingOnlyAffectsTheAuthenticatedOwner() {
        var id = works.getFirst().getIdExternal();
        service.addFavorite(id); service.addFavorite(id);
        assertEquals(1, favorites.count()); assertTrue(service.isFavorite(id));
        authenticate(other); assertFalse(service.isFavorite(id)); service.removeFavorite(id);
        assertEquals(1, favorites.count());
        service.addFavorite(id); assertEquals(2, favorites.count());
        service.removeFavorite(id); assertEquals(1, favorites.count());
        authenticate(reader); assertTrue(service.isFavorite(id));
    }

    @Test void hiddenAndDeletedFavoritesAreFilteredBeforeCountingAndPaginating() {
        for (int i = 0; i < 4; i++) service.addFavorite(works.get(i).getIdExternal());
        works.get(2).setHidden(true); works.get(3).setDeleted(true); em.flush();
        var first = service.favorites(reader.getIdExternal(), PageRequest.of(0, 1));
        var second = service.favorites(reader.getIdExternal(), PageRequest.of(1, 1));
        assertEquals(2, first.getTotalElements()); assertEquals(2, first.getTotalPages());
        assertNotEquals(first.getContent().getFirst().idExternal(), second.getContent().getFirst().idExternal());
        assertThrows(ResourceNotFoundException.class, () -> service.addFavorite(works.get(2).getIdExternal()));
        assertThrows(ResourceNotFoundException.class, () -> service.addFavorite(works.get(3).getIdExternal()));
    }

    @Test void unavailableProfilesAndAnonymousWritesAreRejected() {
        other.setStatus(UserStatus.INACTIVE); em.flush();
        assertThrows(ResourceNotFoundException.class, () -> service.favorites(other.getIdExternal(), PageRequest.of(0, 12)));
        assertThrows(ResourceNotFoundException.class, () -> service.activity(other.getIdExternal()));
        SecurityContextHolder.clearContext();
        assertThrows(AccessDeniedException.class, () -> service.addFavorite(works.getFirst().getIdExternal()));
        assertThrows(AccessDeniedException.class, () -> service.updateAppearance(new ProfileAppearanceRequestDto(1, null)));
    }

    @Test
    void bookFavoritesAreIdempotentAndRemovingOnlyAffectsTheAuthenticatedOwner() {
        var book = BookEntity.builder()
                .googleBookId("favorite-book-test")
                .title("Favorite Book")
                .build();

        em.persist(book);
        em.flush();

        var bookId = book.getIdExternal();

        service.addFavoriteBook(bookId);
        service.addFavoriteBook(bookId);

        assertEquals(1, favoriteBooks.count());
        assertTrue(service.isFavoriteBook(bookId));

        authenticate(other);

        assertFalse(service.isFavoriteBook(bookId));
        service.removeFavoriteBook(bookId);

        assertEquals(1, favoriteBooks.count());

        service.addFavoriteBook(bookId);

        assertEquals(2, favoriteBooks.count());

        service.removeFavoriteBook(bookId);

        assertEquals(1, favoriteBooks.count());

        authenticate(reader);

        assertTrue(service.isFavoriteBook(bookId));
    }

    @Configuration
    @EnableJpaRepositories(basePackageClasses = {
            UserRepository.class,
            StoryRepository.class,
            ReadingStatusRepository.class,
            ChapterRepository.class,
            GroupMemberRepository.class,
            BookRepository.class
    })
    static class Config {
        @Bean DataSource dataSource() { return new DriverManagerDataSource("jdbc:h2:mem:profile-extras;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", ""); }
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource source) {
            var bean = new LocalContainerEntityManagerFactoryBean(); bean.setDataSource(source);
            bean.setPackagesToScan("com.grupo3.BookVerse.features"); bean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            var properties = new Properties(); properties.setProperty("hibernate.hbm2ddl.auto", "create-drop"); bean.setJpaProperties(properties); return bean;
        }
        @Bean PlatformTransactionManager transactionManager(EntityManagerFactory factory) { return new JpaTransactionManager(factory); }
    }
}
