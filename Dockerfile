# syntax=docker/dockerfile:1.7
# Imagen del monolito modular de RedSalud Andina: UN JAR (app/target/redsalud-andina.jar) con los siete
# contextos, UN proceso y UN puerto (8080). El balanceador (ALB) revisa /actuator/health.

# ---------- Etapa 1: compilar el JAR único ----------
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -DskipTests package -pl app -am

# ---------- Etapa 2: imagen de ejecución ----------
FROM eclipse-temurin:21-jre-noble
# La imagen base tarda en recibir los parches de Ubuntu; se aplican aqui. El pipeline pasa la fecha del dia
# para que la cache de capas no deje congelada una actualizacion vieja.
ARG OS_UPDATES_DATE=local
RUN echo "Parches del sistema: ${OS_UPDATES_DATE}" \
    && apt-get update \
    && apt-get upgrade -y \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --home-dir /app app

WORKDIR /app
COPY --from=build /src/app/target/redsalud-andina.jar /app/redsalud-andina.jar

# Perfil por defecto: local (H2 en memoria, todo dentro del proceso).
# Para Aurora/SQS/S3/Cognito se pasa SPRING_PROFILES_ACTIVE=aws y las variables REDSALUD_*.
ENV SPRING_PROFILES_ACTIVE=local \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

USER app
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=90s --retries=3 \
    CMD curl -fs http://127.0.0.1:8080/actuator/health || exit 1
# exec: java queda como PID 1 y recibe el SIGTERM de ECS para apagarse en orden.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/redsalud-andina.jar"]
