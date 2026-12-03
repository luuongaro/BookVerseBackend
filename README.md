# BookVerse Backend

BookVerse Backend is the RESTful API that powers BookVerse, a platform designed for readers and writers to discover books, publish original stories, manage their reading activity, participate in reading communities, and interact around literary content.

The backend centralizes the platform's business logic, persistence, security, and external integrations.

BookVerse was developed as a final degree project at Universidad Tecnológica Nacional (UTN), bringing together the technical and methodological knowledge acquired throughout the program.

## Overview

BookVerse brings together reading management, original content publishing, community interaction, reading goals, subscriptions, and content monetization in a single platform.

The backend provides the services required to:

- Register and manage user accounts
- Authenticate users securely using JWT
- Search and discover books through Google Books
- Create and publish original stories and chapters
- Maintain a personal reading library
- Track reading status and progress
- Define individual reading goals and challenges
- Track reading activity and streaks
- Generate monthly reading summaries
- Participate in collaborative reading groups
- Manage group membership and reading cycles
- Track collaborative reading goals and progress
- Participate in spoiler-aware group discussions
- Review and rate books and stories
- Report content and support moderation workflows
- Manage FREE and PREMIUM subscription plans
- Process PREMIUM subscriptions through Mercado Pago
- Support writers through Tips

## Key Features

### Authentication & Users

- User registration and login
- JWT-based stateless authentication
- Password encryption using BCrypt
- Role-based authorization
- Password recovery through email
- User profile and account management
- Administrative and moderation capabilities

### Books & Google Books

- Search for external books through the Google Books API
- Retrieve and persist relevant book metadata
- Prevent duplicate external book records
- Use book categories for reading challenges
- Integrate books with reading progress, reviews, reading groups, and reading goals

### Stories & Chapters

- Create and manage original stories
- Publish and manage story chapters
- Manage writer ownership and permissions
- Apply publishing restrictions according to subscription rules
- Integrate stories with reading progress, reviews, reading groups, and Tips

### Reading Library & Progress

Users can maintain a personal reading library for books and stories and track their reading progress over time.

Reading progress is centralized in `ReadingStatus`, which acts as the source of truth for individual progress across the platform. Other features reuse this information rather than maintaining independent copies of reading progress.

Users can manage different reading states, update their progress, complete or abandon content, and re-read previously completed works.

### Reading Goals & Streaks

BookVerse includes individual reading tracking features such as:

- Annual reading goals
- Reading challenges
- Challenges based on book categories
- Challenges based on story genres
- Challenges involving BookVerse stories
- Daily reading activity
- Current reading streak
- Longest reading streak
- Total active reading days
- Monthly summaries of completed books

Reading activity is based on actual reading progress rather than simply adding content to the user's library.

### Reading Groups

BookVerse supports collaborative reading communities where users can organize and participate in shared reading activities around books and stories.

Reading group functionality includes:

- Group membership management
- Role-based permissions
- Reading cycles for books and stories
- Participation management for each reading cycle
- Collaborative reading goals
- Dynamic group progress
- Contextual group discussions
- Spoiler-aware comment visibility based on reading progress

Permanent group membership is kept separate from participation in a particular reading cycle.

Individual reading progress remains centralized in `ReadingStatus` and is reused when calculating collaborative progress and determining content visibility.

### Reviews & Moderation

- Reviews and ratings for books and stories
- Review reporting
- Moderation workflows
- Role-based moderation permissions
- Separation between global reviews and contextual reading-group discussions

### Subscriptions

BookVerse supports two subscription plans:

- `FREE`
- `PREMIUM`

Subscription rules define access to plan-restricted functionality, including story publishing limits and other platform capabilities.

PREMIUM subscription payments are integrated with Mercado Pago. The backend manages the corresponding subscription lifecycle and keeps the user's plan synchronized with the subscription status.

### Tips

BookVerse includes a tipping system that allows users to financially support writers.

Tips can be associated with a specific story or sent directly to a user.

## External Integrations

- **Google Books API:** external book search and metadata retrieval
- **Mercado Pago:** PREMIUM subscription payments and subscription status management
- **Email services:** password recovery and application email flows
- **PostgreSQL:** persistent relational database

## Architecture

BookVerse Backend follows a layered architecture that separates API handling, business logic, persistence, security, and data transformation.

The main layers are:

- **Controller:** exposes REST endpoints and handles HTTP requests and responses
- **Service:** contains application logic and business rules
- **Repository:** manages persistence using Spring Data JPA
- **Entity:** represents the persistent domain model
- **DTO:** defines API request and response contracts
- **Mapper:** maps entities and DTOs using MapStruct
- **Security:** manages authentication and authorization
- **Configuration:** manages application and external integration configuration

This separation keeps persistence models isolated from API contracts and centralizes business rules within the service layer.

## Key Business Rules

Some of the main business rules enforced by the backend include:

- Reading progress is centralized and reused across features to prevent duplicated or inconsistent progress information.
- Story publishing capabilities depend on the user's subscription plan.
- Reading groups distinguish permanent membership from participation in individual reading cycles.
- Group progress is calculated dynamically from eligible participant reading progress instead of being stored independently.
- Reading group discussions apply progress-based visibility rules to reduce spoilers.
- Reviews represent general opinions about books or stories, while group comments represent contextual discussions within reading groups.
- Reading streaks are based on actual reading activity.
- Reading challenges count eligible completed content according to the challenge criteria and configured time period.
- Access to protected operations depends on authentication, ownership, group membership, and role permissions where applicable.

## Security

BookVerse uses Spring Security and JWT for authentication and authorization.

### Authentication

- Login using email and password
- JWT-based authentication
- Stateless session management
- Password encryption using BCrypt
- Token validation for protected endpoints
- Centralized handling of authentication errors

### Role-Based Authorization

The backend uses the following application roles:

- `ROLE_USER`
- `ROLE_MODERATOR`
- `ROLE_ADMIN`

Authorization rules combine application roles with contextual permissions such as resource ownership and reading-group membership.

### JWT Authentication Flow

1. The user registers or logs in.
2. The backend validates the provided credentials.
3. A JWT token is generated and returned.
4. The client includes the token in the `Authorization` header when accessing protected endpoints.

Example:

```http
Authorization: Bearer <token>
```

## Technology Stack

- **Java 24**
- **Spring Boot 4.0.6**
- **Spring Web**
- **Spring Data JPA**
- **Hibernate**
- **Spring Security**
- **JWT / JJWT**
- **PostgreSQL**
- **H2** for testing
- **MapStruct**
- **Lombok**
- **Spring Validation**
- **Spring Cache**
- **Spring Mail**
- **Springdoc OpenAPI / Swagger**
- **Mercado Pago Java SDK**
- **Maven**
- **JUnit / Spring Boot Test**
- **Spring Security Test**

## Getting Started

### Prerequisites

Make sure the following tools and services are available:

- Java 24
- Maven
- PostgreSQL

### Installation

1. Clone the repository:

```bash
git clone https://github.com/luuongaro/BookVerse.git
```

2. Navigate to the project directory:

```bash
cd BookVerse
```

3. Configure the environment required by the application, including:

- PostgreSQL database connection
- JWT configuration
- Google Books API credentials
- Email configuration
- Mercado Pago configuration
- Default administrator configuration

4. Run the application:

```bash
mvn spring-boot:run
```

Alternatively, use the included Maven Wrapper:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

5. By default, the backend is available at:

```text
http://localhost:8080
```

## API Documentation

The backend exposes its REST API documentation through Swagger/OpenAPI.

With the application running locally, Swagger UI is available at:

```text
http://localhost:8080/swagger-ui/index.html
```

The repository also includes a Postman collection for testing the main API endpoints.

## Testing

BookVerse Backend includes automated tests for business logic, security, integrations, and key application workflows.

The test environment includes Spring Boot Test, Spring Security Test, and H2.

Run the test suite with:

```bash
mvn test
```

or with the Maven Wrapper:

```bash
./mvnw test
```

On Windows:

```powershell
.\mvnw.cmd test
```

## Future Improvements

Potential future improvements include:

- Advanced recommendations based on reading behavior and preferences
- Extended analytics for reading activity and community engagement
- Additional automated test coverage
- Performance and caching improvements for external integrations

## Repository

GitHub repository:

https://github.com/luuongaro/BookVerse