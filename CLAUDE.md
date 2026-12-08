# CLAUDE.md

Guidance for Claude Code when working in this repository.

## Project

A URL shortener service written in Java 21 with Spring Boot 4.2, Spring Data JPA, Bean Validation, and MySQL. The build uses Gradle with the Kotlin DSL.

- Base package: `com.sourav.url_shortener`
- Entry point: `src/main/java/com/sourav/url_shortener/UrlShortenerApplication.java`
- Config: `src/main/resources/application.yaml`

## Commands

```bash
./gradlew build                 # compile + test
./gradlew test                  # run tests
./gradlew test --tests '<Class>' # run a single test class
./gradlew bootRun               # run the app
```

## Conventions

- Put new code under `com.sourav.url_shortener`, with subpackages by layer (e.g. `controller`, `service`, `repository`, `model`/`entity`, `dto`).
- Use constructor injection, not field injection.
- Validate request DTOs with Jakarta Bean Validation annotations and `@Valid`.
- Never commit credentials. Supply datasource settings through environment variables or an untracked local profile.
- Add or update tests alongside behavior changes. Note that `contextLoads` needs a reachable datasource.
