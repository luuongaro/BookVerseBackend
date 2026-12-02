package com.grupo3.BookVerse.features.status.repository;

import com.grupo3.BookVerse.features.books.domain.BookEntity;
import com.grupo3.BookVerse.features.stories.domain.StoryEntity;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEntity;
import com.grupo3.BookVerse.features.status.domain.ReadingStatusEnum;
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

@SpringJUnitConfig(ReadingGoalCountsRepositoryTest.Config.class)
class ReadingGoalCountsRepositoryTest {
    @Autowired EntityManagerFactory factory;
    @Autowired ReadingStatusRepository readings;

    @Test void annualMonthlyAndGroupedQueriesCountSameEligibleBooks() {
        var em = factory.createEntityManager();
        em.getTransaction().begin();
        var plan = SubscriptionEntity.builder().type(SubscriptionType.FREE).maxStoriesPublished(10).maxActiveStoriesReading(3).build();
        em.persist(plan);
        var user = UserEntity.builder().username("reader").email("reader@example.test").passwordHash("test").subscription(plan).build();
        var other = UserEntity.builder().username("other").email("other@example.test").passwordHash("test").subscription(plan).build();
        em.persist(user); em.persist(other);
        for (int i = 0; i < 9; i++) {
            var book = BookEntity.builder().title("Book " + i).googleBookId("test-" + i).build();
            em.persist(book);
            if (i == 5) book.setDeleted(true);
            var status = ReadingStatusEntity.builder().user(i == 7 ? other : user).book(book)
                    .status(i == 6 ? ReadingStatusEnum.IN_PROGRESS : ReadingStatusEnum.FINISHED)
                    .finishedAt(i == 8 ? null : i == 4 ? LocalDateTime.of(2025, 12, 31, 23, 59) : LocalDateTime.of(2026, 3, 5, 10, 0)).build();
            em.persist(status);
        }
        for (int i = 0; i < 4; i++) {
            var story = StoryEntity.builder().title("Story " + i).description("Description").author(other).build();
            em.persist(story);
            if (i == 3) story.setHidden(true);
            em.persist(ReadingStatusEntity.builder().user(user).story(story).status(ReadingStatusEnum.FINISHED)
                    .finishedAt(i == 2 ? LocalDateTime.of(2025, 12, 31, 23, 59) : LocalDateTime.of(2026, 3, 5, 10, 0)).build());
        }
        em.getTransaction().commit(); em.close();
        var start = LocalDateTime.of(2026, 1, 1, 0, 0);
        var end = start.plusYears(1);
        assertEquals(3, readings.countAvailableStoriesForUser(user.getIdExternal()));
        assertEquals(2, readings.countCompletedStoriesForGoal(user.getIdExternal(), ReadingStatusEnum.FINISHED, start, end));
        assertEquals(4, readings.countFinishedBooksByUserAndDateRange(user.getIdExternal(), ReadingStatusEnum.FINISHED, start, end));
        var grouped = readings.countFinishedBooksByUserGroupedByYear(user.getIdExternal(), ReadingStatusEnum.FINISHED);
        assertEquals(4L, grouped.stream().filter(row -> ((Number) row[0]).intValue() == 2026).mapToLong(row -> ((Number) row[1]).longValue()).sum());
        assertEquals(4, readings.findFinishedBooksByUserAndDateRange(user.getIdExternal(), ReadingStatusEnum.FINISHED,
                LocalDateTime.of(2026, 3, 1, 0, 0), LocalDateTime.of(2026, 4, 1, 0, 0), PageRequest.of(0, 2)).getTotalElements());
    }

    @Configuration @EnableJpaRepositories(basePackageClasses = ReadingStatusRepository.class)
    static class Config {
        @Bean DataSource dataSource() { return new DriverManagerDataSource("jdbc:h2:mem:goal-counts;MODE=PostgreSQL;NON_KEYWORDS=YEAR;DB_CLOSE_DELAY=-1", "sa", ""); }
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
            var bean = new LocalContainerEntityManagerFactoryBean(); bean.setDataSource(dataSource);
            bean.setPackagesToScan("com.grupo3.BookVerse.features"); bean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            var properties = new Properties(); properties.setProperty("hibernate.hbm2ddl.auto", "create-drop"); bean.setJpaProperties(properties); return bean;
        }
        @Bean PlatformTransactionManager transactionManager(EntityManagerFactory factory) { return new JpaTransactionManager(factory); }
    }
}
