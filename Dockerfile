# ── Stage 1: Build Spring Boot application ──────────────────────────────────
FROM maven:3.9.7-eclipse-temurin-21 AS backend-build
WORKDIR /app/backend
COPY backend/pom.xml .
# Download dependencies first (caching layer)
RUN mvn dependency:go-offline -q
COPY backend/src ./src
RUN mvn package -DskipTests -q

# ── Stage 2: Build Next.js frontend ─────────────────────────────────────────
FROM node:20-alpine AS frontend-build
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci --silent
COPY frontend/ .
RUN npm run build

# ── Stage 3: Runtime image ───────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# Copy Spring Boot JAR
COPY --from=backend-build /app/backend/target/*.jar app.jar

# Copy Next.js standalone build
COPY --from=frontend-build /app/frontend/.next/standalone ./frontend
COPY --from=frontend-build /app/frontend/.next/static ./frontend/.next/static
COPY --from=frontend-build /app/frontend/public ./frontend/public

# Create data directories (SQLite db + extratos + logs)
RUN mkdir -p /app/data/extratos /app/data/logs

# Expose ports
EXPOSE 8080 3000

# Health check — Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s \
  CMD wget --quiet --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Start both services using a simple script
COPY docker-entrypoint.sh /app/
RUN chmod +x /app/docker-entrypoint.sh

ENTRYPOINT ["/app/docker-entrypoint.sh"]
