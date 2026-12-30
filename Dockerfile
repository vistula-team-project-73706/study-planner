# Step 1: build the application
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN chmod +x mvnw && ./mvnw -B -DskipTests package

# Step 2: run it in a smaller image
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/study-planner-1.0.0.jar app.jar
USER 1000
# Low memory settings, because free hosting gives the application only 512 MB.
CMD ["java", "-XX:+UseSerialGC", "-Xmx200m", "-Xss512k", "-jar", "app.jar"]
