# Etapa 1: compilar la aplicación
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /app

# Primero solo el pom para cachear las dependencias entre builds
COPY pom.xml .
RUN mvn -q dependency:go-offline

COPY src ./src
RUN mvn -q clean package -DskipTests

# Etapa 2: imagen de ejecución
FROM eclipse-temurin:21-jre

WORKDIR /app

# Ejecutar como usuario sin privilegios
RUN useradd --system --create-home vigicontrol
USER vigicontrol

COPY --from=builder /app/target/vigicontrol-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]
