# ---- Build stage ----
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache dependencies
COPY pom.xml .
COPY mvnw .
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline

# Build application
COPY src src
RUN ./mvnw -q -DskipTests clean package

# ---- Runtime stage ----
FROM eclipse-temurin:21-jre
WORKDIR /app

# Run as non-root user
RUN useradd -r -u 1001 appuser
COPY --from=build /app/target/vehicle-care-backend-1.0.0.jar /app/app.jar
RUN chown appuser:appuser /app/app.jar
USER appuser

ENV PORT=8080
EXPOSE 8080

# Memory cap tuned for Render free tier (512MB container)
ENTRYPOINT ["java", "-Xmx380m", "-jar", "app.jar"]
