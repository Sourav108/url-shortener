# url-shortener

A URL shortening service built with Spring Boot.

## Tech stack

- Java 21
- Spring Boot 4.2 (Web MVC, Data JPA, Validation)
- MySQL
- Gradle (Kotlin DSL)

## Getting started

### Prerequisites

- JDK 21
- A running MySQL instance

### Build and run

```bash
./gradlew build      # compile and run tests
./gradlew bootRun    # start the application
```

### Configuration

Application settings live in `src/main/resources/application.yaml`. Configure the datasource there or with environment variables, for example:

```bash
export SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/url_shortener
export SPRING_DATASOURCE_USERNAME=<user>
export SPRING_DATASOURCE_PASSWORD=<password>
```

Don't commit credentials to the repository.

## Project status

Early stage: the project scaffold is in place and the shortening features are still to be built.
