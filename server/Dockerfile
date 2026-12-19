# syntax=docker/dockerfile:1
# The game server. Build from the repository root (it needs the parent pom and the rules module):
#   docker build -f server/Dockerfile -t churn-of-ages-server .

# ---- Build stage: JDK + Maven -------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY rules rules
COPY server server
# Tests run in CI before any release is built (.github/workflows/release.yml), so not again here.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -q -pl server -am package -DskipTests \
    && cp "$(ls server/target/server-*.jar | grep -v -- '-plain.jar$' | head -1)" /workspace/app.jar

# ---- Runtime stage: JRE only, non-root -----------------------------------------
FROM eclipse-temurin:21-jre
# uid 10001: the secret files on the server are owned by this user (docs/hosting.md).
RUN groupadd --system --gid 10001 churn \
    && useradd --system --uid 10001 --gid churn --no-create-home churn
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
USER churn
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=5 \
    CMD curl -fsS http://localhost:8080/actuator/health || exit 1
# The heap may use up to 75% of the container's memory limit (768 MB in docker-compose.prod.yml).
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
