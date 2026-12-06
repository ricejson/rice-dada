FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml eclipse-formatter.xml ./
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S rice && adduser -S rice -G rice
COPY --from=build --chown=rice:rice /workspace/target/*.jar app.jar
USER rice
EXPOSE 8101
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
