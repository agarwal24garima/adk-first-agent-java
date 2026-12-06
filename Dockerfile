# Runs the agent behind ADK's web server on Cloud Run.
# The ADK docs recommend "gcloud run deploy" with a Dockerfile for Java agents.

FROM maven:3.9-eclipse-temurin-21
WORKDIR /app
COPY pom.xml .
COPY src ./src

# Compile once at build time so the container starts faster
RUN mvn -q compile

# Cloud Run sets PORT. The shell form lets us use it in the command.
CMD mvn -q exec:java \
    -Dexec.mainClass="com.google.adk.web.AdkWebServer" \
    -Dexec.classpathScope="compile" \
    -Dexec.args="--server.port=${PORT:-8080} --adk.agents.source-dir=target"
