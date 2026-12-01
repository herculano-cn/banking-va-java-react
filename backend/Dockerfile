# ── Backend: Spring Boot 3 + Java 21 ─────────────────────────────────────────
FROM maven:3.9.7-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN apk add --no-cache wget
COPY --from=build /app/target/*.jar app.jar
RUN mkdir -p /app/data /app/logs
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
