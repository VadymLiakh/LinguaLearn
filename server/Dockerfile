# Збирання: ./gradlew :server:buildFatJar, далі docker compose up
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY build/libs/lingualearn-server.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
