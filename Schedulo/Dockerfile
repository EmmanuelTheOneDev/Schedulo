# Schedulo backend container image (for Render/Koyeb/Fly.io/Cloud Run).
# Multi-stage: build with Maven + JDK 21, run on a slim JRE.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Resolve dependencies first so source changes don't invalidate the cache.
COPY pom.xml .
RUN mvn -q -B -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

# Hosts usually inject PORT; Spring reads SERVER_PORT via application.properties default.
ENV SERVER_PORT=8080
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
