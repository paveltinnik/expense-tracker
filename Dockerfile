# Stage 0: Frontend
FROM node:20-alpine AS ui
WORKDIR /ui
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build -- --outDir=/ui/dist --emptyOutDir

# Stage 1: Backend build
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew ./
COPY gradle/ gradle/
COPY settings.gradle.kts build.gradle.kts ./
COPY app/ app/
COPY common/ common/
COPY security/ security/
COPY user/ user/
COPY account/ account/
COPY category/ category/
COPY transaction/ transaction/

# UI goes into Spring Boot's static resources
COPY --from=ui /ui/dist app/src/main/resources/static

RUN chmod +x gradlew
RUN ./gradlew :app:bootJar --no-daemon -x test

# Layer extraction for smaller runtime image
RUN java -Djarmode=tools -jar $(ls app/build/libs/*.jar | grep -vE 'plain|sources|javadoc' | head -1) \
    extract --layers --destination /workspace/extracted

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /application

RUN groupadd --system spring && useradd --system --gid spring spring

COPY --from=build --chown=spring:spring /workspace/extracted/dependencies/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/spring-boot-loader/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build --chown=spring:spring /workspace/extracted/application/ ./

USER spring:spring
EXPOSE 8080

# JarLauncher — the correct entrypoint for extracted layers
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", \
            "org.springframework.boot.loader.launch.JarLauncher"]