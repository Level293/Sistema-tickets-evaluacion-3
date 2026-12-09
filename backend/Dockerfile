FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY gradlew ./
COPY gradle/wrapper ./gradle/wrapper
COPY backend/build.gradle.kts backend/settings.gradle.kts ./backend/
COPY backend/src ./backend/src
RUN sh gradlew --no-daemon -p backend bootJar

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/backend/build/libs/*.jar /app/mpaz-api.jar
ENV SPRING_PROFILES_ACTIVE=render
ENV JAVA_TOOL_OPTIONS="-Xmx300m"
EXPOSE 10000
ENTRYPOINT ["java", "-jar", "/app/mpaz-api.jar"]
