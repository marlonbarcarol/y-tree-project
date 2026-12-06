# Build stage: compile and package the executable jar. Tests run separately, not in the image build.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
COPY src src
# Gradle's home (the Gradle distribution and dependency jars) is a BuildKit cache mount. It is
# reused across builds on this machine but is not part of the image, so a code change only
# recompiles instead of downloading everything again. An empty cache still builds, just slower.
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar

# Runtime stage: JRE only, running as a non-root user.
FROM eclipse-temurin:25-jre
# The image has no HTTP client. curl is for the health check in compose.yaml.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
RUN groupadd --system app && useradd --system --gid app app
WORKDIR /app
COPY --from=build /workspace/build/libs/*.jar app.jar
USER app
EXPOSE 8080
# Size the heap from the container memory limit instead of the host's memory.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
