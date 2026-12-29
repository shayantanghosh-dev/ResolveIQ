FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn -B -DskipTests dependency:go-offline
COPY src ./src
RUN SPRING_PROFILES_ACTIVE=hosted-demo RESOLVEIQ_PUBLIC_DEMO=true mvn -B -Dserver.servlet.session.cookie.secure=false test
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --create-home appuser
COPY --from=builder /app/target/resolveiq-0.0.1-SNAPSHOT.jar /app/resolveiq.jar
USER appuser
ENV SPRING_PROFILES_ACTIVE=hosted-demo RESOLVEIQ_DEMO_MODE=false RESOLVEIQ_SIGNUP_ENABLED=false RESOLVEIQ_PUBLIC_DEMO=true
EXPOSE 8080
CMD ["sh", "-c", "test -n "$ADMIN_PASSWORD" && exec java -XX:MaxRAMPercentage=55.0 -jar resolveiq.jar"]
