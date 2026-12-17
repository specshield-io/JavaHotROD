# One image per service: docker build --build-arg SERVICE=customer .
# Build the jars first with `mvn package`; this only packages them.
# Official eclipse-temurin image, pulled from the Amazon ECR Public mirror (no Docker Hub login or rate limit).
FROM public.ecr.aws/docker/library/eclipse-temurin:21-jre
ARG SERVICE
COPY ${SERVICE}/target/app.jar /app/app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
