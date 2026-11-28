# ── Stage 1: Build ───────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /build

# Install Maven
RUN apk add --no-cache maven

# Copy pom.xml first (layer cache for dependencies)
COPY pom.xml ./

# Download dependencies (cached unless pom.xml changes)
RUN mvn dependency:go-offline -q

# Copy source and build the JAR
COPY src/ src/
RUN mvn clean package -DskipTests -q

# ── Stage 2: Runtime ─────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Create non-root user for security
RUN addgroup -S shopsphere && adduser -S shopsphere -G shopsphere

# Copy the built JAR from builder stage
COPY --from=builder /build/target/shopsphere-0.0.1-SNAPSHOT.jar app.jar

RUN mkdir -p /app/uploads && chown -R shopsphere:shopsphere /app
USER shopsphere

# Render assigns port via PORT env variable
EXPOSE 8080

ENTRYPOINT ["java", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
