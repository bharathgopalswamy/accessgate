# Build
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -DskipTests package

# Run
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 accessgate
COPY --from=build /src/target/accessgate-*.jar app.jar
USER accessgate
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
