# syntax=docker/dockerfile:1

# ---------------------------------------------------------------------------
# Etapa 1: build da aplicação com Maven e JDK 21
# ---------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

# Copia primeiro apenas os arquivos de build para aproveitar o cache de camadas.
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src/ src/
# Os testes são executados antes deste build na pipeline do GitHub Actions.
RUN mvn -B clean package -DskipTests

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
