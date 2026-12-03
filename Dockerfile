# Use Playwright's supported Noble image as the source for its pinned browser.
FROM mcr.microsoft.com/playwright/java:v1.55.0-noble AS playwright-browsers

# Build the executable Spring Boot JAR.
FROM eclipse-temurin:27-jdk AS build
WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
RUN chmod +x mvnw
RUN --mount=type=cache,target=/root/.m2 ./mvnw --batch-mode --no-transfer-progress dependency:go-offline
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw --batch-mode --no-transfer-progress package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/dependency

# Keep the runtime image separate from the JDK and build tooling.
FROM eclipse-temurin:27-jre
ENV PLAYWRIGHT_BROWSERS_PATH=/ms-playwright \
    SERVER_PORT=8080
WORKDIR /app
COPY --from=build /workspace/target/demo-0.0.1-SNAPSHOT.jar /app/app.jar
# Reuse Playwright's matching Chromium build and run as a non-root user.
COPY --from=playwright-browsers /ms-playwright /ms-playwright
RUN groupadd --system app \
    && useradd --system --gid app --home-dir /app --shell /usr/sbin/nologin app \
    && chown -R app:app /app /ms-playwright
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
