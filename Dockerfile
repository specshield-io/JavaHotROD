# One image per service: docker build --build-arg SERVICE=customer .
# Build the jars first with `mvn package`; this only packages them.
FROM eclipse-temurin:21-jre
ARG SERVICE
COPY ${SERVICE}/target/app.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
