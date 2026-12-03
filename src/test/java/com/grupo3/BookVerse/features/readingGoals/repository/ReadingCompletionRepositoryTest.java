package com.grupo3.BookVerse.features.readingGoals.repository;

import com.grupo3.BookVerse.features.books.domain.BookEntity;
import com.grupo3.BookVerse.features.stories.domain.StoryEntity;
import com.grupo3.BookVerse.features.readingGoals.domain.ReadingCompletionEntity;
import com.grupo3.BookVerse.features.subscriptions.domain.SubscriptionEntity;
import com.grupo3.BookVerse.features.subscriptions.domain.SubscriptionType;
import com.grupo3.BookVerse.features.users.domain.UserEntity;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(ReadingCompletionRepositoryTest.Config.class)
class ReadingCompletionRepositoryTest {
    @Autowired EntityManagerFactory factory;
    @Autowired ReadingCompletionRepository completions;
    @Test void countsEachCompletionAndKeepsUsersAndYearsSeparate() {
        var em = factory.createEntityManager(); em.getTransaction().begin();
        var plan = SubscriptionEntity.builder().type(SubscriptionType.FREE).maxStoriesPublished(10).maxActiveStoriesReading(3).build(); em.persist(plan);
        var user = UserEntity.builder().username("reader").email("history-reader@example.test").passwordHash("test").subscription(plan).build();
        var other = UserEntity.builder().username("other").email("history-other@example.test").passwordHash("test").subscription(plan).build(); em.persist(user); em.persist(other);
        var book = BookEntity.builder().title("Book").googleBookId("history-book").build(); em.persist(book);
        var story = StoryEntity.builder().title("Story").description("Description").author(other).build(); em.persist(story);
        var first = LocalDateTime.of(2026, 2, 3, 10, 0);
        em.persist(ReadingCompletionEntity.builder().user(user).book(book).finishedAt(first).build());
        em.persist(ReadingCompletionEntity.builder().user(user).book(book).finishedAt(first.plusMonths(1)).build());
        em.persist(ReadingCompletionEntity.builder().user(user).book(book).finishedAt(first.minusYears(1)).build());
        em.persist(ReadingCompletionEntity.builder().user(other).book(book).finishedAt(first).build());
        em.persist(ReadingCompletionEntity.builder().user(user).story(story).finishedAt(first).build());
        em.getTransaction().commit(); em.close();
        var start = LocalDateTime.of(2026, 1, 1, 0, 0); var end = start.plusYears(1);
        assertEquals(2, completions.countBooks(user.getIdExternal(), start, end));
        assertEquals(1, completions.countStories(user.getIdExternal(), start, end));
        assertEquals(3, completions.findVisibleCompletions(user.getIdExternal(), start, end).size());
        var page = completions.findBookCompletions(user.getIdExternal(), start, end, PageRequest.of(0, 1));
        assertEquals(2, page.getTotalElements()); assertEquals(2, page.getTotalPages());
        assertEquals(2L, completions.countBooksGroupedByYear(user.getIdExternal()).stream().filter(row -> ((Number)row[0]).intValue() == 2026).mapToLong(row -> ((Number)row[1]).longValue()).sum());
    }
    @Configuration @EnableJpaRepositories(basePackageClasses = ReadingCompletionRepository.class)
    static class Config {
        @Bean DataSource dataSource() { return new DriverManagerDataSource("jdbc:h2:mem:completion-test;MODE=PostgreSQL;NON_KEYWORDS=YEAR;DB_CLOSE_DELAY=-1", "sa", ""); }
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
            var bean = new LocalContainerEntityManagerFactoryBean(); bean.setDataSource(dataSource); bean.setPackagesToScan("com.grupo3.BookVerse.features"); bean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            var properties = new Properties(); properties.setProperty("hibernate.hbm2ddl.auto", "create-drop"); bean.setJpaProperties(properties); return bean;
        }
        @Bean PlatformTransactionManager transactionManager(EntityManagerFactory factory) { return new JpaTransactionManager(factory); }
    }
}
