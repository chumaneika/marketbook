FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY kafka-support ./kafka-support
COPY api-gateway ./api-gateway
COPY user-service ./user-service
COPY order-service ./order-service
COPY product-service ./product-service
COPY auth-service ./auth-service
COPY review-service ./review-service
COPY notification-service ./notification-service
ARG SERVICE
RUN mvn -B -pl ${SERVICE} -am package -DskipTests && cp ${SERVICE}/target/${SERVICE}-1.0-SNAPSHOT.jar /app.jar
FROM eclipse-temurin:21-jre
RUN command -v curl >/dev/null || (apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*)
COPY --from=build /app.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
