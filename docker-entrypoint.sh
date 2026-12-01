#!/bin/sh
# Start Spring Boot backend and Next.js frontend

echo "Starting Banco AIR Credit Operations System..."

# Start Spring Boot
java -jar /app/app.jar \
  --spring.datasource.url=jdbc:sqlite:/app/data/bancoair.db \
  &

# Wait for backend to be ready
echo "Waiting for Spring Boot (port 8080)..."
until wget -q -O - http://localhost:8080/actuator/health 2>/dev/null | grep -q '"UP"'; do
  sleep 2
done
echo "Spring Boot is ready."

# Start Next.js
cd /app/frontend && node server.js
