# Stage 1: build the jar with Gradle + JDK 21 (so you don't need Java installed locally).
FROM gradle:8.14-jdk21 AS build
WORKDIR /app
COPY settings.gradle.kts build.gradle.kts ./
# Download dependencies first, so Docker caches them and later builds are fast.
RUN gradle dependencies --no-daemon -q > /dev/null
COPY src ./src
# Tests run during the build: a failing test means no image.
RUN gradle test bootJar --no-daemon

# Stage 2: small runtime image with only the Java runtime and the jar.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
