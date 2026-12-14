# Stage 1: Build the library distribution with the Gradle wrapper on JDK 21 (Ubuntu/glibc for protoc).
FROM eclipse-temurin:21-jdk AS build

WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle/ gradle/

# Convert potential Windows CRLF endings in gradlew, grant execute permission, and warm the
# Gradle dependency cache with `./gradlew dependencies` before copying src/ so code edits reuse this layer.
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew dependencies --no-daemon

COPY src/ src/

RUN ./gradlew installDist -x test --no-daemon

# Stage 2: Minimal JRE 21 runtime stage running as a dedicated non-root user.
FROM eclipse-temurin:21-jre AS runtime

WORKDIR /app

RUN groupadd --system library && useradd --system --gid library --no-create-home library && mkdir -p /data && chown -R library:library /data /app

COPY --from=build --chown=library:library /workspace/build/install/library /app

ENV DB_PATH=/data/database.db
ENV GRPC_BIND_HOST=0.0.0.0

EXPOSE 7070
EXPOSE 50051

USER library

CMD ["/app/bin/library"]
