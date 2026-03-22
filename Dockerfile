# Build React UI
FROM node:20-alpine AS frontend
WORKDIR /fe
COPY frontend/package.json frontend/package-lock.json* ./
RUN npm install --ignore-scripts
COPY frontend/ ./
RUN npm run build

# Build Spring Boot (embeds UI in classpath:/static)
FROM maven:3.9-eclipse-temurin-21-alpine AS backend
WORKDIR /build
COPY backend/pom.xml backend/
COPY backend/src backend/src
COPY --from=frontend /fe/dist backend/src/main/resources/static
RUN mvn -f backend/pom.xml -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=backend /build/backend/target/us-intraday-api-1.0.0.jar app.jar
EXPOSE 8080
ENV PORT=8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
