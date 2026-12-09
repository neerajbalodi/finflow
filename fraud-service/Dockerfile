# Single-stage image: copies the jar that `mvn package` already built,
# and bakes in the OpenTelemetry Java agent for auto-instrumentation.
FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S app && adduser -S app -G app
WORKDIR /app

# OpenTelemetry auto-instrumentation agent (HTTP + Kafka + JDBC, no code changes)
ADD https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v2.10.0/opentelemetry-javaagent.jar /otel/opentelemetry-javaagent.jar
RUN chmod 0644 /otel/opentelemetry-javaagent.jar
ENV JAVA_TOOL_OPTIONS="-javaagent:/otel/opentelemetry-javaagent.jar"

COPY target/*.jar app.jar
RUN chown app:app app.jar

USER app
EXPOSE 8088
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
