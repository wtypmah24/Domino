
# Build stage
FROM debian:trixie-slim AS build

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
       maven \
       openjdk-21-jdk \
    && rm -rf /var/lib/apt/lists/*

COPY backend/pom.xml backend/pom.xml
COPY frontend frontend
COPY backend/src backend/src

RUN mvn -f backend/pom.xml -DskipTests package

# Runtime stage
FROM debian:trixie-slim

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
       openjdk-21-jre-headless \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/backend/target/domino-online.jar app.jar

ENV PORT=8080

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
