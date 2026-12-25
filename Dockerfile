
FROM eclipse-temurin:27-jdk-ubi10-minimal AS build

WORKDIR /workspace
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN chmod +x mvnw && ./mvnw -B -DskipTests package

FROM eclipse-temurin:27-jre-ubi10-minimal

WORKDIR /app
RUN microdnf install -y curl && microdnf clean all

COPY --from=build /workspace/target/taskmanager-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]

HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD curl --fail --silent http://127.0.0.1:8080/health || exit 1
