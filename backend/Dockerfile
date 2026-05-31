FROM eclipse-temurin:21-jdk-noble AS builder

WORKDIR /app/backend
COPY shared ../shared
COPY backend/gradlew backend/settings.gradle.kts backend/build.gradle.kts ./
COPY backend/gradle ./gradle
COPY backend/src/main ./src/main

RUN chmod +x ./gradlew
RUN ./gradlew clean bootJar --no-daemon

FROM eclipse-temurin:21-jre-noble

WORKDIR /app

RUN mkdir -p /app/uploads/menu-images

COPY --from=builder /app/backend/build/libs/*.jar app.jar

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod
ENV APP_UPLOAD_MENU_IMAGE_DIR=/app/uploads/menu-images

ENTRYPOINT ["java", "-jar", "app.jar"]
