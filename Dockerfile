FROM node:26-bookworm-slim AS frontend-build
WORKDIR /workspace/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend-build
WORKDIR /workspace/backend
COPY backend/pom.xml ./
RUN mvn -B -ntp dependency:go-offline
COPY backend/src/ ./src/
COPY --from=frontend-build /workspace/frontend/dist/manutencao-computadores-web/browser/ ./src/main/resources/static/
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system spring \
    && useradd --system --gid spring --home-dir /nonexistent --shell /usr/sbin/nologin spring
COPY --from=backend-build --chown=spring:spring /workspace/backend/target/manutencao-computadores-api-1.0.0.jar /app/app.jar
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
USER spring
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:+UseSerialGC", "-XX:ActiveProcessorCount=1", "-Xms64m", "-Xmx224m", "-XX:MaxMetaspaceSize=128m", "-XX:MaxDirectMemorySize=32m", "-Xss512k", "-XX:CICompilerCount=2", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
