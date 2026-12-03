FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY gradlew gradle.properties settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
COPY src ./src
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew bootJar --no-daemon
RUN find build/libs -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' -exec cp {} /app/application.jar \;

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/application.jar ./application.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
