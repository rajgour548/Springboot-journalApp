<div align="center">

# JournalApp — Backend

**A secure, AI-powered journal management backend built with Spring Boot.**

A REST API backend featuring JWT authentication, Google OAuth2, journal management, AI-powered sentiment analysis, and asynchronous Kafka-based processing.

[![Java](https://img.shields.io/badge/Java-8-orange?logo=openjdk)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.16-6DB33F?logo=springboot)](https://spring.io/projects/spring-boot)
[![Security](https://img.shields.io/badge/Security-JWT%20%2B%20OAuth2-orange?logo=springsecurity)](https://spring.io/projects/spring-security)
[![Database](https://img.shields.io/badge/Database-MongoDB-47A248?logo=mongodb)](https://www.mongodb.com/)
[![Cache](https://img.shields.io/badge/Cache-Redis-DC382D?logo=redis)](https://redis.io/)
[![Messaging](https://img.shields.io/badge/Messaging-Apache%20Kafka-231F20?logo=apachekafka)](https://kafka.apache.org/)
[![Build](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven)](https://maven.apache.org/)

</div>

---

## Overview

JournalApp is a Spring Boot backend application that provides REST APIs for managing personal journal entries and generating AI-powered sentiment insights.

It supports secure user authentication through JWT and Google OAuth2, user registration with email verification, password recovery, and user-specific journal management.

The application integrates **MongoDB** for persistent storage, **Redis** for temporary verification data, and **Google Gemini** for sentiment and emotion analysis.

It also demonstrates asynchronous processing through **Spring Scheduling, Apache Kafka, and the Transactional Outbox pattern**.

The application includes two independent Kafka workflows:

- **Journal Mood Analysis:** Creating or updating an entry triggers asynchronous AI-powered sentiment analysis through Kafka, with an Outbox mechanism to reliably publish events.
- **Weekly Sentiment Reports:** A scheduled task prepares weekly sentiment reports, publishes report events to Kafka, and a Kafka consumer processes those events to send emails through Brevo.

The backend is designed to work with a separate React frontend application.

## Features

- Sign up with email verification, log in with a username and password, or sign in with Google.
- Recover a forgotten username or reset a password by email.
- Create, read, update and delete personal journal entries.
- Automatic sentiment (positive, neutral or negative) and emotion analysis of new and edited entries.
- Dashboard with total entries, entries this month, overall mood, mood distribution, frequent emotions and current writing streak.
- Weekly email report for users with sentiment analysis enabled.
- Account deletion, which also removes the user's journal entries.

## Architecture

```mermaid
flowchart TB
    Client[React Frontend]
    Backend[Spring Boot Backend<br/>REST APIs]

    Security[Spring Security<br/>JWT + Google OAuth2]
    Controllers[REST Controllers]
    Services[Service Layer]

    Mongo[(MongoDB Atlas<br/>Users, Journal Entries<br/>& Outbox Events)]
    Redis[(Redis Cloud<br/>Verification Data)]

    Gemini[Google Gemini API<br/>Sentiment Analysis]
    Brevo[Brevo Email API]

    subgraph MoodAnalysis[Journal Mood Analysis Workflow]
        Outbox[Transactional Outbox]
        OutboxPublisher[Outbox Publisher]
        MoodKafka[(journal-mood-analysis-events)]
        MoodConsumer[Journal Mood Analysis Consumer]
    end

    subgraph WeeklyReports[Weekly Sentiment Email Workflow]
        Scheduler[Weekly Scheduled Task]
        WeeklyProducer[Kafka Producer]
        WeeklyKafka[(weekly-sentiment-events)]
        WeeklyConsumer[Weekly Sentiment Email Consumer]
    end

    Client -->|HTTP Requests| Backend
    Backend --> Security
    Security --> Controllers
    Controllers --> Services

    Services --> Mongo
    Services --> Redis
    Services --> Brevo

    Services -->|Save journal and outbox event| Mongo
    Mongo --> Outbox
    Outbox --> OutboxPublisher
    OutboxPublisher --> MoodKafka
    MoodKafka --> MoodConsumer
    MoodConsumer --> Mongo
    MoodConsumer --> Gemini

    Scheduler --> Services
    Scheduler --> WeeklyProducer
    WeeklyProducer --> WeeklyKafka
    WeeklyKafka --> WeeklyConsumer
    WeeklyConsumer --> Brevo
```

### Components and responsibilities

| Component | Responsibility |
|---|---|
| Spring Boot Backend | Exposes REST APIs and coordinates application functionality. |
| Spring Security | Handles authentication and authorization using JWT and Google OAuth2. |
| Controllers | Handle incoming HTTP requests and return API responses. |
| Service Layer | Contains business logic, journal operations, and external integrations. |
| MongoDB Atlas | Persists user information, journal entries, and Outbox events. |
| Redis | Stores temporary signup and verification data with expiry, and caches dashboard statistics. |
| Google Gemini | Analyzes journal content for sentiment and emotion insights. |
| Brevo | Handles verification, password recovery, and email delivery workflows. |
| Spring Scheduler | Initiates weekly sentiment report generation and Outbox event publishing. |
| Transactional Outbox | Stores events alongside journal changes for reliable asynchronous processing. |
| Kafka Producer | Publishes journal mood analysis and weekly report events to Kafka. |
| Kafka Consumer | Processes mood analysis events and weekly report events asynchronously. |

### Data storage and external integrations

| Integration | Purpose |
|---|---|
| MongoDB Atlas | Persistent application data storage, including journal entries and Outbox events. |
| Redis Cloud | Temporary signup data, verification codes and the dashboard cache. |
| Google Gemini API | AI-powered sentiment and emotion analysis. |
| Google OAuth2 | External authentication and login. |
| Brevo API | Transactional email delivery. |
| Ntail Kafka | Messaging infrastructure for asynchronous journal analysis and weekly report processing. |

## Technology stack

- **Language:** Java 8
- **Application framework:** Spring Boot 2.7.16
- **Security:** Spring Security, JWT, Google OAuth2 / OpenID Connect
- **Database:** MongoDB Atlas
- **Caching / temporary storage:** Redis (verification data and dashboard cache)
- **Messaging:** Apache Kafka (Ntail)
- **Event reliability:** Transactional Outbox pattern
- **AI integration:** Google Gemini API
- **Email service:** Brevo Transactional Email API
- **Build tool:** Maven
- **Validation:** Bean Validation
- **Testing:** JUnit, Spring Boot Test
- **Utilities:** Lombok, JJWT

**Frontend:** React, Vite, TypeScript, and Material UI are used in a separate repository.

## Authentication and authorization

The application supports two authentication mechanisms:

### JWT authentication

The application uses JWT-based authentication to secure protected API endpoints.

The general authentication flow is:

1. A user registers or logs in using the supported authentication mechanism.
2. The backend authenticates the user.
3. A JWT is issued after successful authentication.
4. The client includes the token in subsequent protected requests.

Example request header:

```http
Authorization: Bearer <JWT_TOKEN>
```

Spring Security validates the token and applies the configured authorization rules before allowing access to protected resources.

### Google OAuth2

Users can also authenticate through Google OAuth2.

The application integrates Google login with Spring Security OAuth2 and uses the authenticated Google account information to establish the application user session.

### Account security

- Passwords are stored using BCrypt hashing.
- Signup passwords need at least 8 characters with uppercase, lowercase, number and special character.
- Verification codes are 6 digits, single-use and expire after 5 minutes.
- A new code can be requested after 60 seconds, and a code is invalidated after 5 wrong attempts.
- Login tokens expire after 1 hour. Password reset tokens expire after 10 minutes and cannot be used to access the API.

## User workflows

### Signup

```mermaid
flowchart LR
    A[POST /public/signup] --> B[Pending signup stored in Redis]
    B --> C[Code emailed through Brevo]
    C --> D[POST /public/signup/verify]
    D --> E[Account created in MongoDB]
```

Use `POST /public/signup/resend-code` to request a new code.

### Password reset

1. `POST /public/send-code` emails a verification code.
2. `POST /public/verify` checks the code and returns a `resetToken`.
3. `POST /public/auth/reset-password` sets the new password using that token.

### Google sign-in

1. The frontend opens `/oauth2/authorization/google` in a popup.
2. The backend accepts only verified Google email addresses.
3. An existing account with the same email is linked, otherwise a new account is created.
4. The JournalApp JWT is sent back to the frontend window using `postMessage`, and the popup closes.

## API reference

The application runs locally on port `8080` by default. With the app running, interactive documentation is at `http://localhost:8080/swagger-ui/index.html`.

### Public APIs (no token needed)

| Method | Path | Purpose |
|---|---|---|
| POST | `/public/signup` | Start registration |
| POST | `/public/signup/verify` | Verify signup code |
| POST | `/public/signup/resend-code` | Resend signup code |
| POST | `/public/login` | Log in and receive a JWT |
| POST | `/public/forgot-username` | Email the username |
| POST | `/public/send-code` | Send password reset code |
| POST | `/public/verify` | Verify reset code |
| POST | `/public/auth/reset-password` | Set a new password |

### Journal APIs (token required)

| Method | Path | Purpose |
|---|---|---|
| GET | `/journal` | List your entries |
| POST | `/journal` | Create an entry |
| GET | `/journal/id/{myId}` | Get an entry |
| PUT | `/journal/id/{myId}` | Update an entry |
| DELETE | `/journal/id/{myId}` | Delete an entry |

### User APIs (token required)

| Method | Path | Purpose |
|---|---|---|
| GET | `/user/home` | Name, email and greeting |
| GET | `/user/dashboard` | Journal statistics |
| PUT | `/user` | Update profile |
| DELETE | `/user` | Delete account |

## Dashboard caching

```mermaid
flowchart LR
    A[GET /user/dashboard] --> B{In Redis?}
    B -->|Yes| C[Return cached statistics]
    B -->|No| D[Calculate from journal entries]
    D --> E[Cache for 5 minutes]
    E --> C
```

The cached value is cleared when an entry is created, updated or deleted, and when its mood analysis finishes.

## Background processing and Kafka

JournalApp uses Spring Scheduling and Apache Kafka to implement two asynchronous processing workflows.

### Journal Mood Analysis workflow

Journal mood analysis is triggered when a journal entry is created or updated.

The application uses the **Transactional Outbox pattern** to ensure that the journal entry and its corresponding event are stored before asynchronous processing begins. On update, the previous analysis is cleared and a new event is created.

```mermaid
flowchart TD
    A[Create Journal Entry] --> B[JournalEntryService]
    B --> C[Save Journal Entry]
    B --> D[Create Outbox Event]
    C --> E[(MongoDB)]
    D --> E
    E --> F[Outbox Publisher]
    F --> G[Publish Event to Kafka]
    G --> H[journal-mood-analysis-events]
    H --> I[Journal Mood Analysis Consumer]
    I --> J[Fetch Journal Entry]
    J --> K[Check Existing Sentiment]
    K --> L[Google Gemini API]
    L --> M[Save Sentiment and Emotion Analysis]
    M --> E
```

**Workflow:**

1. A journal entry is created through the journal API.
2. `JournalEntryService` saves the journal entry and creates a corresponding `OutboxEvent`.
3. Both operations are stored together in MongoDB.
4. `JournalMoodAnalysisOutboxPublisher` checks for pending Outbox events every 5 seconds.
5. Pending events are published to the `journal-mood-analysis-events` Kafka topic.
6. Successfully published events are marked as published in the Outbox.
7. `JournalMoodAnalysisConsumerService` receives the journal ID from Kafka.
8. The consumer fetches the journal entry and checks whether sentiment analysis already exists.
9. Google Gemini processes the journal content and generates sentiment and emotion insights.
10. The analysis results are saved to MongoDB.

**Reliability:**

- The Outbox pattern helps prevent journal creation from succeeding without its corresponding event being persisted.
- Pending events can be picked up by the publisher in subsequent polling cycles.
- Duplicate event delivery is possible, so the consumer checks existing analysis to avoid unnecessary repeated processing.
- A failed message is retried 3 times (2 seconds apart for mood analysis, 1 second for weekly reports), then sent to a dead-letter topic.

The API responds without waiting for Gemini, so sentiment and emotions appear on the entry shortly afterwards.

### Weekly sentiment report workflow

The scheduled task runs every Monday at 9:00 AM.

```mermaid
flowchart TD
    A[Weekly Scheduled Task] --> B[Retrieve Eligible Users]
    B --> C[Collect Journal Entries<br/>from Previous Seven Days]
    C --> D[Calculate Sentiment<br/>and Emotion Statistics]
    D --> E[Prepare Weekly Report]
    E --> F[Publish Event to Kafka]
    F --> G[weekly-sentiment-events]
    G --> H[Weekly Sentiment Email Consumer]
    H --> I[Send Report through Brevo]
```

**Workflow:**

1. The scheduler identifies users who have sentiment analysis enabled.
2. Journal entries from the previous seven days are collected.
3. Sentiment distribution, dominant sentiment, emotion distribution, and daily mood trends are calculated.
4. Weekly report data is prepared.
5. The report event is published to Kafka.
6. The Kafka consumer receives and processes the event.
7. The report is delivered through the Brevo email API.

The email includes the number of entries analyzed, dominant sentiment, sentiment and emotion distribution, daily mood trend and overall dashboard statistics. Journal content is not included.

### Kafka configuration

| Configuration | Value |
|---|---|
| Kafka provider | Ntail |
| Journal mood analysis topic | `journal-mood-analysis-events` |
| Journal mood analysis dead-letter topic | `journal-mood-analysis-events.DLT` |
| Weekly report topic | `weekly-sentiment-events` |
| Weekly report consumer group | `sentiment-group` |
| Weekly report dead-letter topic | `weekly-sentiment-events.DLT` |

The two workflows use separate publishers, consumers, and Kafka configurations.

The Journal Mood Analysis workflow uses the Transactional Outbox pattern, while the weekly report workflow publishes scheduled report events directly to Kafka.

## Project structure

The backend follows a layered Spring Boot architecture.

```text
src/
└── main/
    ├── java/
    │   └── net/engineeringdigest/journalApp/
    │       ├── Cache/
    │       ├── config/
    │       ├── controller/
    │       ├── dto/
    │       ├── entities/
    │       ├── Enum/
    │       ├── exception/
    │       ├── repository/
    │       ├── scheduler/
    │       ├── service/
    │       └── utils/
    │
    └── resources/
        └── application.properties
```

| Package | Responsibility |
|---|---|
| `controller` | Handles incoming REST API requests. |
| `service` | Implements application business logic and integrations. |
| `repository` | Handles database access. |
| `entities` | Defines persistent application models, including Outbox events. |
| `dto` | Contains data transfer objects and Kafka message payloads. |
| `config` | Contains application and integration configurations. |
| `exception` | Handles application exceptions. |
| `scheduler` | Contains scheduled background-processing and Outbox publishing logic. |
| `Cache` | Contains cache-related components. |
| `utils` | Contains reusable utility classes. |

## Local setup

### Prerequisites

Prepare the following before running the application:

- Java Development Kit (JDK) 8
- Maven
- IntelliJ IDEA or another Java IDE
- MongoDB Atlas access
- Redis Cloud access
- Ntail Kafka credentials
- Google OAuth2 credentials
- Brevo API credentials
- Google Gemini API key

### 1. Clone the repository

```bash
git clone https://github.com/rajgour548/Springboot-journalApp.git
```

Move into the project directory:

```bash
cd Springboot-journalApp
```

### 2. Configure environment variables

The application uses environment variables to supply sensitive credentials and external-service configuration.

In IntelliJ IDEA, open:

**Run → Edit Configurations → Environment Variables**

Configure the following variables:

| Environment Variable | Purpose |
|---|---|
| `JWT_SECRET` | Secret used for JWT signing. |
| `mongo_uri` | MongoDB Atlas connection URI. |
| `db_name` | MongoDB database name. |
| `redis_host` | Redis host. |
| `redis_port` | Redis port. |
| `redis_username` | Redis username. |
| `redis_password` | Redis password. |
| `google_oauth2_client_id` | Google OAuth2 client ID. |
| `google_oauth2_client_secret` | Google OAuth2 client secret. |
| `FRONTEND_URL` | Frontend origin used in the OAuth2 authentication flow. |
| `brevo_api_key` | Brevo API key. |
| `brevo_api_url` | Brevo API endpoint. |
| `brevo_sender_email` | Sender email address. |
| `brevo_sender_name` | Sender display name. |
| `GEMINI_API_KEY` | Google Gemini API key. |
| `KAFKA_SASL_USERNAME` | Kafka SASL username. |
| `KAFKA_SASL_PASSWORD` | Kafka SASL password. |

> **Important:** Use your own credentials. Never commit API keys, database connection strings, JWT secrets, or other sensitive configuration to GitHub.

### 3. Verify external services

Before starting the application, make sure:

- MongoDB Atlas is accessible.
- Redis Cloud is reachable using the configured credentials.
- Ntail Kafka credentials are valid.
- Google OAuth2 credentials are correctly configured.
- Brevo API access is available.
- Google Gemini API access is available.

### 4. Build the application

From the project root, execute:

```bash
mvn clean install
```

### 5. Run the application

Start the application using Maven:

```bash
mvn spring-boot:run
```

Alternatively, run the main Spring Boot application class directly from IntelliJ IDEA after configuring the environment variables.

The application uses port `8080` by default.

## Error handling and validation

The application uses centralized exception handling and request validation to provide consistent error responses.

- Custom exceptions are used for application-specific error conditions.
- Request validation helps reject invalid input.
- Global exception handling manages application errors.
- Verification cooldown and related exceptions are handled centrally.
- Logging is used at important processing and integration failure points to support debugging.
- API responses communicate the result of requests to the client.

## Security and configuration notes

- Never commit credentials or secrets to the repository.
- Keep environment-specific values in local IDE run configurations.
- Use strong JWT signing secrets.
- Protect MongoDB and Redis credentials.
- Keep OAuth2 client secrets and third-party API keys private.
- Ensure the configured frontend origin matches the frontend application.
- Use valid Kafka credentials and the correct external service configuration.

## Current scope

This repository contains the **JournalApp backend only**.

It includes authentication, user and journal management, email verification, password recovery, AI-powered sentiment and emotion analysis, Redis-based temporary storage, and Kafka-based asynchronous processing.

The backend implements a Transactional Outbox workflow for journal mood analysis and a separate scheduled Kafka workflow for weekly sentiment email reports.

The React frontend is maintained separately. The backend can be run locally using Maven.

---

<div align="center">

**Built to explore Java backend development with Spring Boot, security, databases, AI integration, and event-driven processing.**

</div>
