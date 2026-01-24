FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY target/soap-service.jar soap-service.jar

EXPOSE 8086

ENTRYPOINT ["java", "-jar", "soap-service.jar"]
