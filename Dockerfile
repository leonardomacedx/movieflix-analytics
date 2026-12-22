# syntax=docker/dockerfile:1

# ---------------------------------------------------------------------------
# Etapa 1: build da aplicação com Maven e JDK 21
# ---------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

# Copia o POM e o código-fonte; o cache do repositório Maven (/root/.m2)
# é persistido entre builds via BuildKit cache mount (compatível com GHA cache).
COPY pom.xml ./
COPY src/ src/

# Os testes são executados antes deste build na pipeline do GitHub Actions.
# Reduz o paralelismo HTTP e aumenta retries/backoff para evitar HTTP 429 do Maven Central em runners de CI.
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B clean package -DskipTests \
      -Daether.connector.basic.threads=2 \
      -Daether.transport.http.retryHandler.count=5 \
      -Daether.transport.http.retryHandler.interval=10000 \
      -Daether.transport.http.retryHandler.serviceUnavailable=429,502,503,504

# ---------------------------------------------------------------------------
# Etapa 2: imagem final apenas com o JRE e a aplicação empacotada
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jre

WORKDIR /deployments

RUN useradd --create-home --uid 1001 appuser

COPY --from=build --chown=appuser:appuser /build/target/quarkus-app/ /deployments/

USER appuser

EXPOSE 8080

ENV QUARKUS_HTTP_HOST=0.0.0.0

ENTRYPOINT ["java", "-jar", "/deployments/quarkus-run.jar"]
