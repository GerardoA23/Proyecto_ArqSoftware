# Runtime image
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Copy jar from local build
COPY target/*.jar app.jar

# Expose port
EXPOSE 8084

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
