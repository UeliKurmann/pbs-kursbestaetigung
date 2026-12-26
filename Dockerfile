FROM maven:3.10-eclipse-temurin-25 AS build
WORKDIR /app
COPY . /app
RUN mvn clean package

FROM eclipse-temurin:25-jre-alpine
COPY --from=build /app/target/quarkus-app/ /app/
WORKDIR /app
RUN adduser -S -D -H benevole
USER benevole
# leaves room for non-heap memory, 75% gets OOM-killed under load with a 512m limit
CMD ["java", "-XX:MaxRAMPercentage=50.0", "-jar", "quarkus-run.jar"]
