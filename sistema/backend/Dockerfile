# ===== Build stage =====
# Java 17 (java.version do pom). Spring Boot 3.4.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Cache de dependencias: copia so o pom primeiro.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Codigo + empacotamento (testes rodam na pipeline/local; imagem so empacota).
COPY src ./src
RUN mvn -B -q -DskipTests package

# ===== Runtime stage =====
FROM eclipse-temurin:17-jre
WORKDIR /app

# Usuario nao-root.
RUN groupadd -r app && useradd -r -g app app
COPY --from=build /app/target/equipe-0.0.1-SNAPSHOT.jar app.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
