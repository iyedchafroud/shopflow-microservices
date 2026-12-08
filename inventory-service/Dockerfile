# ---- Stage 1: Maven build (Debian/glibc image required for protoc) ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY contracts ./contracts
COPY inventory-service ./inventory-service
RUN mvn -f inventory-service/pom.xml -B -q -DskipTests package

# ---- Stage 2: lightweight runtime image, non-root user ----
FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S app && adduser -S app -G app && mkdir -p /data && chown app:app /data
WORKDIR /app
COPY --from=build /build/inventory-service/target/*.jar app.jar
USER app
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh","-c","exec java $JAVA_OPTS -jar app.jar"]
