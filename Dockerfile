# Build and test the application with the same Java version as pom.xml.
FROM eclipse-temurin:27-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
COPY sql/ sql/
RUN sh ./mvnw --batch-mode --no-transfer-progress verify

# The runtime image needs the JAR and Java, not the source or build tools.
FROM eclipse-temurin:27-jre AS runtime
WORKDIR /app
COPY --from=build /workspace/target/tsp-0.0.1-SNAPSHOT.jar app.jar
USER 10001:10001
EXPOSE 5000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
