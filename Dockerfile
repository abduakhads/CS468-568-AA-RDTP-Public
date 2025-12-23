# Stage 1: Build the application
FROM maven:3.9-eclipse-temurin-11 AS build
WORKDIR /app

# Copy pom.xml and source code
COPY pom.xml .
COPY src ./src

# Build the application
RUN mvn -q -DskipTests clean package

# Stage 2: Create the runtime image
FROM eclipse-temurin:11-jre
WORKDIR /app

# Copy the built JAR from the build stage
COPY --from=build /app/target/rdtp-client-deps.jar ./rdtp-client-deps.jar

# Create downloads directory
RUN mkdir -p downloads

# Set the entrypoint to run the application
ENTRYPOINT ["java", "-jar", "rdtp-client-deps.jar"]

