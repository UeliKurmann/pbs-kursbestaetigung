FROM maven:3.10-eclipse-temurin-25 AS build
WORKDIR /app
COPY . /app
RUN mvn clean package

FROM eclipse-temurin:25-jre-alpine
COPY --from=build /app/target/quarkus-app/ /app/
WORKDIR /app
CMD ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "quarkus-run.jar"]
