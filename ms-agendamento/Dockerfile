# ================= STAGE 1: Build =================
# Maven com JDK 21 compila o ms-agendamento e o módulo commons (o serviço depende do pom pai e do commons).
# O contexto de build é a raiz do repositório.
# O cache do Maven fica em um cache mount do BuildKit, então dependências baixadas
# são reaproveitadas entre builds mesmo quando o código muda.
# Testes não rodam aqui: o CI (mvn verify) já os executa.
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /workspace
COPY . .

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -pl ms-agendamento -am package -DskipTests


# ================= STAGE 2: Runtime =================
# Imagem Alpine com apenas o JRE 21. A JDK completa fica só no stage de build.
FROM eclipse-temurin:21-jre-alpine

# Usuário e grupo dedicados: a aplicação não roda como root.
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

COPY --from=build /workspace/ms-agendamento/target/*.jar app.jar

RUN chown -R appuser:appgroup /app

USER appuser

# Porta do ms-agendamento (server.port=8082 em application.yaml).
EXPOSE 8082

# MaxRAMPercentage: a JVM respeita o limite de memória do container.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
