# syntax=docker/dockerfile:1

# ---- Build stage: compile and package the app with the Maven Wrapper ----
FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /workspace

# The wrapper downloads Maven itself and needs curl plus unzip (or tar) to do it.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl unzip \
    && rm -rf /var/lib/apt/lists/*

# Copy only the build descriptors first so dependency downloads are cached
# as a separate layer and reused while just the source code changes.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
# Tests already run in CI (.github/workflows/ci.yml); skipping them keeps image builds fast.
RUN ./mvnw -B -q -DskipTests package \
    && cp target/*.jar app.jar

# ---- Runtime stage: only a JRE and the packaged jar ----
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Run as an unprivileged user instead of root.
RUN groupadd --system app && useradd --system --gid app --no-create-home app
COPY --from=build --chown=app:app /workspace/app.jar app.jar
USER app

# JVM flags sized for small containers (e.g. Render free, 512 MB): heap from the
# container limit, serial GC, smaller thread stacks, C1 only for a faster start.
# The platform can override them by setting JAVA_TOOL_OPTIONS.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
# Default port; most platforms override it through the PORT variable.
ENV PORT=8081
EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
