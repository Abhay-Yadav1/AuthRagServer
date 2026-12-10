# Stage 1: Build executable JAR
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

# Pehle sirf pom.xml copy karke dependencies cache karo (rebuild fast rahega)
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Ab source code copy karke fat JAR banao
COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Lightweight Java 21 Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Non-root user for security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /workspace/target/ragauthserver-*.jar app.jar
RUN chown appuser:appgroup app.jar
USER appuser

EXPOSE 9000

ENTRYPOINT ["java", "-jar", "app.jar"]