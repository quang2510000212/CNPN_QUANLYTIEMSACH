# syntax=docker/dockerfile:1
# Backend Thư viện RBAC: multi-stage (build bằng Maven, chạy bằng JRE, user không phải root)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package \
    && cp "$(ls target/*.jar | grep -v '\.original$' | head -n 1)" /build/app.jar

FROM eclipse-temurin:21-jre
RUN groupadd --system app && useradd --system --gid app --create-home app \
    && mkdir -p /app/uploads && chown -R app:app /app
WORKDIR /app
COPY --from=build --chown=app:app /build/app.jar app.jar
USER app
ENV SERVER_PORT=8081 \
    UPLOAD_DIR=/app/uploads \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8081
VOLUME ["/app/uploads"]
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
