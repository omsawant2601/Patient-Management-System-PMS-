FROM maven:3.9.9-eclipse-temurin-21-alpine AS build

WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B package

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
RUN addgroup -S app \
    && adduser -S app -G app \
    && mkdir -p /data/patient-images \
    && chown -R app:app /app /data/patient-images

COPY --from=build --chown=app:app /workspace/target/backend-0.0.1-SNAPSHOT.jar /app/app.jar

ENV CLINICARE_UPLOAD_DIR=/data/patient-images

EXPOSE 10000
VOLUME ["/data/patient-images"]
USER app

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
