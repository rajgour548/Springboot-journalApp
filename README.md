 <div align="center">

# JournalApp — Backend

**A secure, AI-powered journal management backend built with Spring Boot.**

A REST API backend featuring JWT authentication, Google OAuth2, journal management, AI-powered sentiment analysis, and asynchronous weekly reports.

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

The application integrates **MongoDB** for persistent storage, **Redis** for temporary verification data, and **Google Gemini** for sentiment analysis.

It also demonstrates asynchronous processing through **Spring Scheduling and Apache Kafka**. A scheduled task prepares weekly sentiment reports, publishes report events to Kafka, and a Kafka consumer processes those events to send emails through Brevo.

The backend is designed to work with a separate React frontend application.

## Architecture

```mermaid
flowchart TB
    Client[React Frontend]
    Backend[Spring Boot Backend<br/>REST APIs]

    Security[Spring Security<br/>JWT + Google OAuth2]
    Controllers[REST Controllers]
    Services[Service Layer]

    Mongo[(MongoDB Atlas<br/>Users & Journal Entries)]
    Redis[(Redis Cloud<br/>Verification Codes)]

    Gemini[Google Gemini API<br/>Sentiment Analysis]
    Brevo[Brevo Email API]

    Scheduler[Weekly Scheduled Task]
    KafkaProducer[Kafka Producer]
    Kafka[(Ntail Kafka<br/>weekly-sentiment-events)]
    KafkaConsumer[Kafka Consumer]

    Client -->|HTTP Requests| Backend
    Backend --> Security
    Security --> Controllers
    Controllers --> Services

    Services --> Mongo
    Services --> Redis
    Services --> Gemini
    Services --> Brevo

    Scheduler --> Services
    Scheduler --> KafkaProducer
    KafkaProducer --> Kafka
    Kafka --> KafkaConsumer
    KafkaConsumer --> Brevo
```

### Components and responsibilities

| Component | Responsibility |
|---|---|
| Spring Boot Backend | Exposes REST APIs and coordinates application functionality. |
| Spring Security | Handles authentication and authorization using JWT and Google OAuth2. |
| Controllers | Handle incoming HTTP requests and return API responses. |
| Service Layer | Contains business logic, journal operations, and external integrations. |
| MongoDB Atlas | Persists user information and journal entries. |
| Redis | Stores temporary verification data with expiration and supports verification workflows. |
| Google Gemini | Analyzes journal content for sentiment and emotion insights. |
| Brevo | Handles verification, password recovery, and email delivery workflows. |
| Spring Scheduler | Initiates weekly sentiment report generation. |
| Kafka Producer | Publishes weekly report events to Kafka. |
| Kafka Consumer | Processes report events and sends weekly reports through Brevo. |

### Data storage and external integrations

| Integration | Purpose |
|---|---|
| MongoDB Atlas | Persistent application data storage. |
| Redis Cloud | Temporary verification-code storage and related verification operations. |
| Google Gemini API | AI-powered sentiment and emotion analysis. |
| Google OAuth2 | External authentication and login. |
| Brevo API | Transactional email delivery. |
| Ntail Kafka | Messaging infrastructure for asynchronous weekly report processing. |

## Technology stack

- **Language:** Java 8
- **Application framework:** Spring Boot 2.7.16
- **Security:** Spring Security, JWT, Google OAuth2 / OpenID Connect
- **Database:** MongoDB Atlas
- **Caching / temporary storage:** Redis
- **Messaging:** Apache Kafka (Ntail)
- **AI integration:** Google Gemini API
- **Email service:** Brevo Transactional Email API
- **Build tool:** Maven
- **API documentation:** Swagger UI, OpenAPI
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
- Email verification is supported during registration.
- Password recovery is handled through email-based verification.
- Protected APIs enforce authentication and authorization.

## API reference

The backend exposes REST endpoints for authentication, user management, journal operations, and AI integration.

The application runs locally on port `8080` by default.

### Swagger UI

Interactive API documentation is available at:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI specification:

```text
http://localhost:8080/v3/api-docs
```

Swagger UI allows developers to explore available endpoints, inspect request and response formats, and execute API requests.

### Main API groups

| API Group | Base Path | Purpose |
|---|---|---|
| Public APIs | `/public` | Registration, login, email verification, and account recovery. |
| Journal APIs | `/journal` | Journal entry management. |
| User APIs | `/user` | User profile and dashboard operations. |
| Admin APIs | `/admin` | Administrative operations. |
| Gemini Test API | `/test/gemini` | Gemini integration testing. |

Refer to Swagger UI for the complete endpoint list, HTTP methods, request parameters, and response formats.

## Background processing and Kafka

JournalApp uses Spring Scheduling and Apache Kafka to process weekly sentiment reports asynchronously.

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
    G --> H[Kafka Consumer]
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

### Kafka configuration

| Configuration | Value |
|---|---|
| Kafka provider | Ntail |
| Topic | `weekly-sentiment-events` |
| Consumer group | `sentiment-group` |
| Dead-letter topic | `weekly-sentiment-events.DLT` |

This design separates scheduled report generation from email delivery and demonstrates event-driven asynchronous processing.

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
| `entities` | Defines persistent application models. |
| `dto` | Contains data transfer objects. |
| `config` | Contains application and integration configurations. |
| `exception` | Handles application exceptions. |
| `scheduler` | Contains scheduled background-processing logic. |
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
git clone <YOUR_BACKEND_REPOSITORY_URL>
```

Move into the project directory:

```bash
cd <PROJECT_DIRECTORY>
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

### 6. Access the API documentation

After successful startup, open:

```text
http://localhost:8080/swagger-ui/index.html
```

You can now explore and test the available APIs.

## Error handling and validation

The application uses centralized exception handling and request validation to provide consistent error responses.

- Custom exceptions are used for application-specific error conditions.
- Request validation helps reject invalid input.
- Global exception handling manages application errors.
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

It includes authentication, user and journal management, email verification, password recovery, AI-powered sentiment analysis, Redis-based temporary storage, and Kafka-based weekly report processing.

The React frontend is maintained separately. The backend can be run locally using Maven and its APIs can be explored through Swagger UI.

---

<div align="center">

**Built to explore Java backend development with Spring Boot, security, databases, AI integration, and event-driven processing.**

</div>