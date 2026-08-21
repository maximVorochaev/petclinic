FROM eclipse-temurin:21-jre

# Безопасность
RUN addgroup --system app && adduser --system app --ingroup app

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75"

WORKDIR /app
USER app
