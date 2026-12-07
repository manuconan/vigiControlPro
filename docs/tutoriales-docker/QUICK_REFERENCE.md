# ⚡ QUICK REFERENCE (Referencia Rápida)

## Los 4 Archivos que Creé para ti

### 1️⃣ Dockerfile
```dockerfile
# Cómo se compila tu aplicación
FROM maven:3.9.6-eclipse-temurin-21 as builder
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app/target/vigicontrol-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Ubicación:** `/vigicontrol_final/Dockerfile`

**Para qué sirve:** Define cómo construir la imagen Docker de tu aplicación

---

### 2️⃣ docker-compose.yml (Actualizado)
```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: ${POSTGRES_DB}
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
    ports:
      - "5432:5432"
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - vigicontrol-network

  app:
    build: .
    ports:
      - "8082:8082"
    environment:
      SPRING_DATASOURCE_URL: ${SPRING_DATASOURCE_URL}
      SPRING_DATASOURCE_USERNAME: ${SPRING_DATASOURCE_USERNAME}
      SPRING_DATASOURCE_PASSWORD: ${SPRING_DATASOURCE_PASSWORD}
    depends_on:
      postgres:
        condition: service_healthy
    networks:
      - vigicontrol-network

networks:
  vigicontrol-network:
    driver: bridge
volumes:
  postgres_data:
```

**Ubicación:** `/vigicontrol_final/docker-compose.yml`

**Para qué sirve:** Orquesta múltiples contenedores (app + base de datos)

---

### 3️⃣ .env (Configuración)
```env
# PostgreSQL
POSTGRES_DB=vigicontrolpro
POSTGRES_USER=postgres
POSTGRES_PASSWORD=TU_CONTRASEÑA

# Spring Boot
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/vigicontrolpro
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=TU_CONTRASEÑA
SPRING_JPA_HIBERNATE_DDL_AUTO=update
JWT_SECRET=CAMBIA_ESTE_SECRETO_POR_UNO_LARGO_Y_ALEATORIO
JWT_EXPIRATION=86400000
```

**Ubicación:** `/vigicontrol_final/.env`

**Para qué sirve:** Centraliza variables de configuración

**⚠️ IMPORTANTE:** Agregar a `.gitignore`:
```
.env
```

---

### 4️⃣ application-docker.properties (Opcional)
```properties
server.port=8082
spring.application.name=vigicontrol
spring.datasource.url=jdbc:postgresql://postgres:5432/vigicontrolpro
spring.datasource.username=postgres
spring.datasource.password=TU_CONTRASEÑA
spring.jpa.open-in-view=false
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
jwt.secret=CAMBIA_ESTE_SECRETO_POR_UNO_LARGO_Y_ALEATORIO
jwt.expiration=86400000
```

**Ubicación:** `/vigicontrol_final/application-docker.properties`

**Para qué sirve:** Configuración alternativa para Docker (no es obligatoria)

---

## Comandos Esenciales

### 🚀 INICIAR

```bash
# Construir e iniciar todo
docker compose up --build

# Iniciar sin reconstruir
docker compose up

# Iniciar en background
docker compose up -d

# Reconstruir solo un servicio
docker compose up -d --build app
```

### 🛑 DETENER

```bash
# Detener (preserva datos)
docker compose stop

# Detener y eliminar contenedores
docker compose down

# Eliminar INCLUYENDO datos
docker compose down -v

# Eliminar todo incluyendo imágenes
docker compose down -v --rmi all
```

### 📊 MONITOREO

```bash
# Ver estado de contenedores
docker compose ps

# Ver logs (últimas 50 líneas)
docker compose logs --tail=50

# Ver logs en tiempo real
docker compose logs -f app

# Ver logs de un servicio específico
docker compose logs postgres

# Ver logs con timestamps
docker compose logs -f --timestamps app
```

### 🔧 EJECUTAR COMANDOS

```bash
# Entrar en terminal del contenedor
docker compose exec app bash

# Ejecutar comando en contenedor
docker compose exec app ls -la

# Conectar a base de datos
docker compose exec app psql -U postgres -d vigicontrolpro -h postgres

# Ver variables de entorno
docker compose exec app env | grep SPRING

# Ver si el puerto está en uso
docker compose exec app lsof -i :8082
```

### 🧪 TESTING

```bash
# Verificar que docker-compose.yml es válido
docker compose config --quiet && echo "✅ Valid"

# Ver qué servicios están definidos
docker compose config | grep "services:" -A 20

# Probar conexión a BD
docker compose exec app pg_isready -U postgres -h postgres

# Listar tablas en la BD
docker compose exec app psql -U postgres -d vigicontrolpro -h postgres -c "\dt"

# Registrar usuario (test API)
curl -X POST http://localhost:8082/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username":"admin",
    "password":"admin123",
    "role":"ROLE_ADMIN"
  }'
```

### 🧹 LIMPIAR

```bash
# Eliminar contenedores parados
docker container prune

# Eliminar imágenes no usadas
docker image prune

# Eliminar volúmenes no usados
docker volume prune

# Limpiar todo de una vez
docker system prune -a
```

---

## Flujo de Trabajo Típico

### Día 1: Levantamiento inicial
```bash
cd /vigicontrol_final

# Construir imágenes
docker compose build

# Iniciar servicios
docker compose up -d

# Verificar
docker compose ps

# Ver logs
docker compose logs -f app
```

### Desarrollo: Cambiar código
```bash
# 1. Editar código en src/
# (cambios en Java, properties, etc)

# 2. Reconstruir
docker compose up -d --build app

# 3. Ver logs
docker compose logs -f app
```

### Debug: Si algo falla
```bash
# 1. Ver logs completos
docker compose logs

# 2. Entrar en contenedor
docker compose exec app bash

# 3. Probar conectividad a BD
psql -U postgres -d vigicontrolpro -h postgres -c "SELECT 1;"

# 4. Salir y revisar docker-compose.yml
exit
cat docker-compose.yml

# 5. Si es serio, limpiar y reiniciar
docker compose down -v
docker compose up -d
```

### Deployment: Cambiar configuración
```bash
# 1. Editar .env (credenciales, URLs, etc)
vi .env

# 2. Reconocer cambios
docker compose down
docker compose up -d

# 3. Verificar
docker compose exec app env | grep SPRING
```

---

## Problemas y Soluciones Rápidas

| Problema | Comando | Solución |
|----------|---------|----------|
| **Puerto ocupado** | `lsof -i :8082` | `docker compose down` |
| **BD no responde** | `docker compose logs postgres` | Revisar healthcheck |
| **App no conecta a BD** | Cambiar `localhost` por `postgres` | Editar docker-compose.yml |
| **Datos persistentes** | `docker compose down -v` | Elimina volúmenes |
| **Recompilación lenta** | `docker compose build --no-cache` | Recompila desde 0 |
| **Contenedor se apaga** | `docker compose logs app \| tail` | Ver causa del error |
| **Variables no pasan** | `docker compose config` | Verificar .env |

---

## Estructura de Directorios Final

```
vigicontrol_final/
├── .env                              ← Configuración (NO en git)
├── .gitignore                        ← Incluir: .env
├── Dockerfile                        ← Cómo construir imagen
├── docker-compose.yml                ← Orquestación de servicios
├── application-docker.properties     ← Config alternativa (opcional)
├── TUTORIAL_DOCKER.md                ← Este tutorial
├── EJEMPLOS_PRACTICOS.md             ← Ejemplos paso a paso
├── pom.xml
├── mvnw
├── src/
│   ├── main/
│   │   ├── java/com/manuel/vigicontrol/
│   │   │   ├── VigicontrolApplication.java
│   │   │   ├── auth/
│   │   │   ├── incident/
│   │   │   ├── intervention/
│   │   │   ├── security/
│   │   │   ├── shift/
│   │   │   └── user/
│   │   └── resources/
│   │       └── application.properties
│   └── test/
└── target/ (generado después de compilar)
```

---

## Línea de tiempo: De error a solución

```
ANTES (❌):
├─ No hay Dockerfile
├─ docker-compose.yml solo tiene postgres
├─ localhost:5432 en application.properties
├─ Credenciales hardcodeadas
└─ Resultado: "Port already in use" o "Connection refused"

AHORA (✅):
├─ Dockerfile compila con Maven
├─ docker-compose.yml tiene app + postgres
├─ postgres:5432 (nombre del servicio)
├─ Variables en .env
└─ Resultado: Aplicación corriendo correctamente
```

---

## Los 5 Cambios Clave

### 1. Dockerfile
**Antes:** No existía
**Después:** Compila app con Maven en 2 stages

### 2. docker-compose.yml
**Antes:** Solo PostgreSQL
**Después:** PostgreSQL + Spring Boot App + network + healthcheck

### 3. Connection string
**Antes:** `localhost:5432`
**Después:** `postgres:5432`

### 4. Variables
**Antes:** Hardcodeadas en application.properties
**Después:** En .env, referenciadas en docker-compose.yml

### 5. Inicio
**Antes:** Sin esperar a que BD esté lista
**Después:** `depends_on` + `healthcheck` = orden correcto

---

## Verificación Final (Ejecuta esto)

```bash
# 1. Limpia
docker compose down -v

# 2. Construye
docker compose up --build -d

# 3. Espera 10 segundos
sleep 10

# 4. Verifica
docker compose ps
# Debe ver:
# vigicontrol-app     Up
# vigicontrol-postgres Up (healthy)

# 5. Prueba BD
docker compose exec app psql -U postgres -d vigicontrolpro -h postgres -c "SELECT COUNT(*) FROM users;"

# 6. Prueba API
curl -s http://localhost:8082/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"test123","role":"ROLE_VIGILANTE"}' | jq .

# Si todo responde: ✅ FUNCIONANDO CORRECTAMENTE
```

---

## Archivos para Estudiar

### 📖 Recomendado para aprender:

1. **Este archivo (QUICK_REFERENCE.md)** - Resumen rápido
2. **TUTORIAL_DOCKER.md** - Explicación detallada de CADA CONCEPTO
3. **EJEMPLOS_PRACTICOS.md** - Cómo debuggear paso a paso
4. **Dockerfile** - El archivo que compila tu app
5. **docker-compose.yml** - Cómo orquesta servicios
6. **.env** - Variables de configuración

### Orden de lectura:
1. Primero: Este QUICK_REFERENCE (5 min)
2. Luego: EJEMPLOS_PRACTICOS (20 min - practica comandos)
3. Después: TUTORIAL_DOCKER (30 min - entiende conceptos)
4. Final: Lee los archivos yml y entiende qué hace cada línea

---

## Cheat Sheet Visual

```
┌─────────────────────────────────────┐
│         docker compose up           │
└──────────────┬──────────────────────┘
               │
        ┌──────┴──────┐
        │             │
    ┌───▼────┐   ┌───▼────┐
    │ Dockerfile        │
    │ ├─Stage 1: BUILD  │     ┌──────────────┐
    │ │  mvn compile    │────→│ JAR compilado│
    │ ├─Stage 2: RUNTIME│     └──────────────┘
    │ │  java -jar      │
    │ └────────────────┘
    │
    ├─ docker-compose.yml
    │  ├─ postgres service
    │  │  └─ healthcheck ✅
    │  └─ app service
    │     ├─ depends_on postgres
    │     ├─ environment vars from .env
    │     └─ network: vigicontrol-network
    │
    ├─ .env
    │  ├─ POSTGRES_PASSWORD=...
    │  └─ SPRING_DATASOURCE_URL=...
    │
    └─ RESULT:
       ├─ Container: vigicontrol-app (8082) ✅
       └─ Container: vigicontrol-postgres (5432) ✅
```

---

## 🎯 Resumen de Una Línea

**Antes:** No compilaba ni conectaba a BD
**Ahora:** Dockerfile + docker-compose actualizado + .env = ✅ Funciona

---

**¡Todo listo para estudiar y entender Docker! 🚀**

