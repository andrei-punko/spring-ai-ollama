FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN sh ./gradlew --no-daemon dependencies > /dev/null

COPY src src
RUN sh ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /workspace/build/libs/spring-ai-ollama-0.0.1-SNAPSHOT.jar app.jar

USER 10001
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
