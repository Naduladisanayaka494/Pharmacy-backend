# Stage 1: Build Stage (Maven + JDK 21)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Cache Maven dependencies first for faster rebuilds
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and package the executable WAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Lightweight Runtime Stage (JRE 21 Alpine)
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Install curl for container health checks
RUN apk add --no-cache curl

# Create a non-root user for container security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Prepare writable directories for prescription uploads and rolling logs
RUN mkdir -p /app/uploads/prescriptions /app/logs \
    && chown -R appuser:appgroup /app

# Copy the built WAR artifact from builder stage
COPY --from=builder /app/target/*.war /app/app.war
RUN chown appuser:appgroup /app/app.war

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.war"]