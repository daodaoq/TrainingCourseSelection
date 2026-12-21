# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY . .

RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S xuetu && adduser -S -G xuetu xuetu
COPY --from=build --chown=xuetu:xuetu /app/xuetu-app/target/xuetu-app-2.0.0.jar app.jar
USER xuetu
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=60.0","-jar","/app/app.jar"]


