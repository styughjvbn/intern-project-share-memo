# Repository Guidelines

## Project Structure & Module Organization

This is a Java 17 Spring Boot API built with Gradle. Main code lives under `src/main/java/com/intern/memo`.

- `domain/`: business entities and domain rules (`memo`, `tag`, `mention`, `fileasset`, etc.).
- `application/`: service layer, DTOs, and ports that define use cases and adapter boundaries.
- `adapter/`: web controllers, markdown integration, persistence/storage adapters, and JPA entities.
- `config/`, `security/`, `common/`: configuration, security helpers, responses, and authorization utilities.
- `src/main/resources/`: Spring profile files and static demo assets.
- `src/test/java/`: JUnit tests, mostly integration-style service and markdown tests.
- `src/test/resources/markdown/`: markdown/CommonMark spec fixtures used by parser tests.

Generated output belongs in `build/`; local uploads are stored in `memo-uploads/`.

## Build, Test, and Development Commands

Use the Gradle wrapper:

- `./gradlew.bat clean build`: compile, test, and build on Windows.
- `./gradlew.bat test`: run the JUnit test suite.
- `./gradlew.bat bootRun --args='--spring.profiles.active=local'`: start the API with the local Spring profile.
- `./gradlew.bat clean`: remove generated build output.

On Unix-like shells, replace `gradlew.bat` with `./gradlew`.

## Coding Style & Naming Conventions

Follow the existing Java style: 4-space indentation, package-private helpers when possible, and clear class names by responsibility. Use `PascalCase` for classes, `camelCase` for methods and fields, and `UPPER_SNAKE_CASE` for constants. Keep domain logic in `domain`, use cases in `application.service`, and framework code in `adapter` or `config`.

Lombok is available; follow nearby classes instead of adding avoidable boilerplate.

## Testing Guidelines

Tests use JUnit 5 through `spring-boot-starter-test`. Name test classes with `*Test`, or `*IntegrationTest` for Spring-backed service tests. Keep fixtures in `src/test/resources` and shared Java fixtures in `src/test/java/com/intern/memo/support/fixture`.

Run `./gradlew.bat test` before opening a pull request. Add tests when changing markdown parsing, service rules, persistence adapters, authorization checks, or controllers.

## Commit & Pull Request Guidelines

Git history only contains an initial commit, so no strict convention is established. Use short, imperative subjects such as `Add memo reaction endpoint` or `Fix markdown task list parsing`.

Pull requests should include a concise description, reason for the change, test results, and any API or configuration impact. Link issues when available. Include screenshots or request/response examples for static-demo or API contract changes.

## Security & Configuration Tips

Do not commit secrets or machine-specific credentials in `application-*.yml`. Prefer profile-specific local configuration for development. Treat `memo-uploads/` as runtime data, not source code, unless a test fixture explicitly needs a file sample.
