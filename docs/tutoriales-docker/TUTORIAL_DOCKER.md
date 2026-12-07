# 📚 TUTORIAL COMPLETO: SOLUCIÓN DE ERRORES EN DOCKER

## Tabla de contenidos
1. [Los Problemas Identificados](#los-problemas-identificados)
2. [Por Qué Estos Eran Problemas](#por-qué-estos-eran-problemas)
3. [Las Soluciones Implementadas](#las-soluciones-implementadas)
4. [Explicación Detallada de Cada Solución](#explicación-detallada-de-cada-solución)
5. [Cómo Funciona Todo Junto](#cómo-funciona-todo-junto)
6. [Verificación y Testing](#verificación-y-testing)
7. [Comandos Útiles](#comandos-útiles)

---

## Los Problemas Identificados

### ❌ Problema #1: No existía un `Dockerfile`

**¿Qué encontré?**
```bash
# Cuando busqué archivos Dockerfile en tu proyecto:
$ find . -name "Dockerfile"
# No devolvía nada ❌
```

**¿Por qué es un problema?**
- Docker necesita saber cómo **compilar y empaquetar** tu aplicación Java
- Sin Dockerfile, Docker no puede crear una imagen de tu app
- El `docker-compose.yml` solo tenía PostgreSQL, pero faltaba la aplicación

**¿Qué pasaría si lo intentaras sin Dockerfile?**
```
Error: build context does not contain a Dockerfile
```

---

### ❌ Problema #2: `docker-compose.yml` incompleto

**¿Qué encontré?**
```yaml
services:
  postgres:
    image: postgres:16
    # ... configuración solo de PostgreSQL
    
# Faltaba la aplicación Spring Boot
```

**¿Por qué es un problema?**
- `docker-compose.yml` orquesta **múltiples contenedores**
- Solo tenía la base de datos, pero no la aplicación
- No había comunicación entre servicios

---

### ❌ Problema #3: Conexión a BD con `localhost`

**¿Qué encontré en `application.properties`?**
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/vigicontrolpro
```

**¿Por qué es un problema en Docker?**
- En Docker, cada contenedor es como una "máquina independiente"
- `localhost` dentro del contenedor `app` se refiere a **sí mismo**, no a PostgreSQL
- Es como si le dijeras a un amigo en otra habitación: "Conectate a localhost" 🙅

**Visualización del problema:**
```
Contenedor APP              Contenedor PostgreSQL
┌─────────────────┐        ┌─────────────────┐
│ Spring Boot     │        │ PostgreSQL      │
│ localhost:5432  │ ──X──→ │ localhost       │
│ ❌ FALLA         │        │ (no escucha)    │
└─────────────────┘        └─────────────────┘
```

---

### ❌ Problema #4: Sin variables de entorno centralizadas

**¿Qué encontré?**
- Las credenciales estaban hardcodeadas en `application.properties`
- No había forma fácil de cambiar configuración según el ambiente
- Las mismas credenciales en desarrollo y producción ⚠️

---

## Por Qué Estos Eran Problemas

### Flujo que intentabas pero no funcionaba:
```
1. $ docker compose up
   ↓
2. Docker intenta construir la imagen 'app'
   ↓
3. ❌ No encuentra Dockerfile
   ↓
4. Falla la construcción
```

---

## Las Soluciones Implementadas

### ✅ Solución #1: Crear `Dockerfile`

**Archivo creado:** `/vigicontrol_final/Dockerfile`

```dockerfile
# Stage 1: Build the application
FROM maven:3.9.6-eclipse-temurin-21 as builder

WORKDIR /app

# Copy pom.xml and source
COPY pom.xml .
COPY src ./src

# Build the application
RUN mvn clean package -DskipTests

# Stage 2: Runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy the built jar from builder stage
COPY --from=builder /app/target/vigicontrol-0.0.1-SNAPSHOT.jar app.jar

# Expose the application port
EXPOSE 8082

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**¿Cómo funciona?**

```
┌─────────────────────────────────────────────────────────┐
│ STAGE 1: BUILDER (Compilación)                          │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  FROM maven:3.9.6-eclipse-temurin-21 as builder        │
│  ↓                                                      │
│  ✅ Descarga imagen Maven + Java 21                    │
│                                                         │
│  COPY pom.xml .                                         │
│  COPY src ./src                                         │
│  ↓                                                      │
│  ✅ Copia tu código al contenedor                      │
│                                                         │
│  RUN mvn clean package -DskipTests                      │
│  ↓                                                      │
│  ✅ Compila tu proyecto Maven                          │
│  ✅ Crea JAR en /app/target/                           │
│                                                         │
│  Resultado: vigicontrol-0.0.1-SNAPSHOT.jar ✅          │
│                                                         │
└─────────────────────────────────────────────────────────┘
                          ↓
                    (El JAR compilado)
                          ↓
┌─────────────────────────────────────────────────────────┐
│ STAGE 2: RUNTIME (Ejecución)                            │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  FROM eclipse-temurin:21-jre                           │
│  ↓                                                      │
│  ✅ Descarga imagen Java 21 (sin Maven, más pequeña)  │
│                                                         │
│  COPY --from=builder /app/target/*.jar app.jar         │
│  ↓                                                      │
│  ✅ Copia el JAR compilado del stage 1                │
│                                                         │
│  EXPOSE 8082                                            │
│  ↓                                                      │
│  ✅ Indica que la app escucha en puerto 8082           │
│                                                         │
│  ENTRYPOINT ["java", "-jar", "app.jar"]                │
│  ↓                                                      │
│  ✅ Comando para ejecutar la aplicación                │
│                                                         │
│  Imagen final = 400MB (con Java + JAR)                 │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

**¿Por qué dos stages (multi-stage build)?**

| Sin multi-stage | Con multi-stage |
|---|---|
| Imagen incluye Maven (700MB) | Imagen solo Java runtime (400MB) |
| Más lenta de descargar | Más rápida |
| Código fuente en la imagen | Solo el JAR compilado |
| Menos segura | Más segura |

---

### ✅ Solución #2: Actualizar `docker-compose.yml`

**Archivo actualizado:** `/vigicontrol_final/docker-compose.yml`

**ANTES:**
```yaml
services:
  postgres:
    image: postgres:16
    # ... solo base de datos
```

**DESPUÉS:**
```yaml
services:
  postgres:
    image: postgres:16
    container_name: vigicontrol-postgres
    environment:
      POSTGRES_DB: ${POSTGRES_DB}
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - vigicontrol-network

  app:
    build: .
    container_name: vigicontrol-app
    ports:
      - "8082:8082"
    environment:
      SPRING_DATASOURCE_URL: ${SPRING_DATASOURCE_URL}
      SPRING_DATASOURCE_USERNAME: ${SPRING_DATASOURCE_USERNAME}
      SPRING_DATASOURCE_PASSWORD: ${SPRING_DATASOURCE_PASSWORD}
      SPRING_JPA_HIBERNATE_DDL_AUTO: ${SPRING_JPA_HIBERNATE_DDL_AUTO}
      JWT_SECRET: ${JWT_SECRET}
      JWT_EXPIRATION: ${JWT_EXPIRATION}
    depends_on:
      postgres:
        condition: service_healthy
    networks:
      - vigicontrol-network

volumes:
  postgres_data:

networks:
  vigicontrol-network:
    driver: bridge
```

**¿Qué cambió y por qué?**

#### 🔧 1. Agregué el servicio `app`

```yaml
app:
  build: .                    # ← Busca el Dockerfile en este directorio
  container_name: vigicontrol-app
  ports:
    - "8082:8082"            # ← Mapea puerto: externo:interno
```

#### 🔧 2. Variables de entorno (en lugar de hardcodeadas)

```yaml
environment:
  SPRING_DATASOURCE_URL: ${SPRING_DATASOURCE_URL}
  # ↑ Lee desde el archivo .env
```

**¿Cómo lee desde `.env`?**
```
docker-compose.yml
        ↓
    ${VARIABLE}
        ↓
    .env (VARIABLE=valor)
```

#### 🔧 3. Cambié `localhost` a `postgres`

```yaml
# ANTES (❌ no funcionaba):
SPRING_DATASOURCE_URL: jdbc:postgresql://localhost:5432/vigicontrolpro

# DESPUÉS (✅ funciona):
SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/vigicontrolpro
                                        ↑
                              Nombre del servicio en docker-compose
```

**¿Por qué funciona con el nombre del servicio?**

Docker tiene un **DNS interno** que resuelve nombres de servicios:

```
┌─────────────────────────────────────────────┐
│ Red Docker: vigicontrol-network             │
├─────────────────────────────────────────────┤
│                                             │
│  postgres:5432  ← DNS interno de Docker   │
│  ↓                                         │
│  192.168.0.2:5432 (IP real del contenedor)│
│                                             │
│  app:8082       ← DNS interno de Docker   │
│  ↓                                         │
│  192.168.0.3:8082 (IP real del contenedor)│
│                                             │
└─────────────────────────────────────────────┘
```

#### 🔧 4. `depends_on` con healthcheck

```yaml
app:
  depends_on:
    postgres:
      condition: service_healthy
```

**¿Qué hace?**
- No inicia `app` hasta que `postgres` esté listo
- Sin esto, `app` intentaría conectar a una BD que aún no está lista

```
Cronología ANTES (❌):
┌──────────────┐  ┌──────────────┐
│ PostgreSQL   │  │ App          │
│ iniciando... │  │ conectando   │ ❌ BD no está lista
└──────────────┘  └──────────────┘
         5s              0s

Cronología DESPUÉS (✅):
┌──────────────┐
│ PostgreSQL   │
│ iniciando    │
│ ✅ listo     │
└──────────────┘
         5s
              ↓
         ┌──────────────┐
         │ App          │
         │ conectando   │ ✅ BD está lista
         └──────────────┘
              6s
```

#### 🔧 5. Red personalizada

```yaml
networks:
  vigicontrol-network:
    driver: bridge
```

**¿Para qué sirve?**
- Aisla tus contenedores en una red privada
- Los contenedores se pueden comunicar solo entre sí
- Acceso a DNS interno de Docker

---

### ✅ Solución #3: Crear archivo `.env`

**Archivo creado:** `/vigicontrol_final/.env`

```env
# PostgreSQL Configuration
POSTGRES_DB=vigicontrolpro
POSTGRES_USER=postgres
POSTGRES_PASSWORD=TU_CONTRASEÑA

# Spring Boot Configuration
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/vigicontrolpro
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=TU_CONTRASEÑA
SPRING_JPA_HIBERNATE_DDL_AUTO=update
JWT_SECRET=CAMBIA_ESTE_SECRETO_POR_UNO_LARGO_Y_ALEATORIO
JWT_EXPIRATION=86400000
```

**¿Para qué sirve `.env`?**

```
┌─────────────────────────────────────┐
│ Arquitectura de configuración       │
├─────────────────────────────────────┤
│                                     │
│  .env (desarrollo)                  │
│  ├─ POSTGRES_PASSWORD=TU_CONTRASEÑA       │
│  ├─ JWT_SECRET=...                 │
│  └─ ...                             │
│      ↓                              │
│  docker-compose.yml                 │
│  ├─ ${POSTGRES_PASSWORD}            │
│  ├─ ${JWT_SECRET}                   │
│  └─ ...                             │
│      ↓                              │
│  Contenedores Docker                │
│  ├─ Variable = TU_CONTRASEÑA               │
│  ├─ Variable = valor                │
│  └─ ...                             │
│                                     │
└─────────────────────────────────────┘
```

**Ventajas:**
- ✅ Separar configuración del código
- ✅ Fácil cambiar valores sin editar docker-compose.yml
- ✅ No commitear secrets a git (agregar `.env` a `.gitignore`)
- ✅ Diferentes `.env` para desarrollo, staging, producción

---

## Explicación Detallada de Cada Solución

### 🔍 Solución #1: Dockerfile - Paso a Paso

#### Línea 1-2: `FROM maven:3.9.6-eclipse-temurin-21 as builder`

```dockerfile
FROM maven:3.9.6-eclipse-temurin-21 as builder
```

**¿Qué significa?**
- `FROM`: Descarga una imagen base de Docker Hub
- `maven:3.9.6`: Versión específica de Maven
- `eclipse-temurin-21`: Java 21 (runtime necesario para Maven)
- `as builder`: Nombra este stage como "builder"

**¿Qué tiene esta imagen?**
```
maven:3.9.6-eclipse-temurin-21
├─ Java 21 (JDK completo)
├─ Maven 3.9.6
└─ Herramientas de compilación
```

#### Línea 3: `WORKDIR /app`

```dockerfile
WORKDIR /app
```

**¿Qué hace?**
- Crea el directorio `/app` en el contenedor
- Todos los comandos siguientes se ejecutan aquí
- Es como hacer `cd /app` automáticamente

```
Contenedor
└─ /
   └─ app/         ← Aquí copiaremos nuestro código
      ├─ pom.xml
      ├─ src/
      └─ target/   (se creará después de compilar)
```

#### Línea 5-6: `COPY pom.xml .` y `COPY src ./src`

```dockerfile
COPY pom.xml .
COPY src ./src
```

**¿Qué hace?**
- Copia `pom.xml` desde tu máquina (host) al contenedor
- Copia la carpeta `src/` desde tu máquina al contenedor
- Sintaxis: `COPY origen destino`

```
Tu máquina                    Contenedor
/vigicontrol_final/          /app/
├─ pom.xml                   ├─ pom.xml
├─ Dockerfile         ────→  └─ src/
└─ src/                          ├─ main/
   ├─ main/                       └─ test/
   └─ test/
```

**¿Por qué COPY en lugar de git clone?**
- `COPY`: Más rápido (los archivos ya están locales)
- `git clone`: Requeriría credenciales, más lento

#### Línea 8: `RUN mvn clean package -DskipTests`

```dockerfile
RUN mvn clean package -DskipTests
```

**¿Qué hace?**
- Ejecuta Maven dentro del contenedor
- `clean`: Limpia compilaciones anteriores
- `package`: Compila el código y crea el JAR
- `-DskipTests`: No ejecuta tests (ahorra tiempo)

**Paso a paso:**
```
mvn clean
├─ Elimina /target (compilaciones anteriores)
└─ ✅ Done

mvn package
├─ Descarga dependencias desde Maven Central
├─ Compila Java
├─ Crea JAR: /app/target/vigicontrol-0.0.1-SNAPSHOT.jar
└─ ✅ Done
```

**Resultado:**
```
/app/target/
└─ vigicontrol-0.0.1-SNAPSHOT.jar (el ejecutable)
```

#### Línea 10-11: Stage 2 - Runtime

```dockerfile
FROM eclipse-temurin:21-jre

WORKDIR /app
```

**¿Por qué un nuevo `FROM`?**
- El stage 1 (builder) ya terminó su trabajo
- Ya no necesitamos Maven (que es pesado)
- Descargamos una imagen **más pequeña** con solo Java

**Comparación de tamaño:**
```
maven:3.9.6-eclipse-temurin-21
└─ 700MB (Java + Maven + herramientas)

eclipse-temurin:21-jre
└─ 350MB (Java + runtime mínimo)

Ahorro: 50% de tamaño ✅
```

#### Línea 14: `COPY --from=builder`

```dockerfile
COPY --from=builder /app/target/vigicontrol-0.0.1-SNAPSHOT.jar app.jar
```

**¿Qué hace?**
- Copia el JAR compilado del stage 1
- Lo renombra a `app.jar` (más corto)
- Solo copia el JAR, no el código fuente ✅

```
Stage 1 (builder)          Stage 2 (runtime)
/app/target/
└─ vigicontrol-...jar  ──→  /app/
                            └─ app.jar

Código fuente ❌ (no se copia)
Dependencies ❌ (no se copia)
```

#### Línea 16: `EXPOSE 8082`

```dockerfile
EXPOSE 8082
```

**¿Qué hace?**
- Documenta que el contenedor escucha en puerto 8082
- **No abre automáticamente el puerto**
- Es informativo (lo actual se configura en docker-compose)

```
docker-compose.yml:
ports:
  - "8082:8082"   ← Aquí es donde se mapea realmente
                    ^ externo : interno ^
```

#### Línea 18: `ENTRYPOINT`

```dockerfile
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**¿Qué hace?**
- Comando a ejecutar cuando inicia el contenedor
- Es como escribir: `java -jar app.jar`

**¿Qué sucede cuando haces `docker run`?**
```
1. Docker inicia el contenedor
2. Ejecuta automáticamente: java -jar app.jar
3. Spring Boot se inicia
4. La aplicación escucha en puerto 8082
```

---

### 🔍 Solución #2: docker-compose.yml - Detalles

#### La magia de `depends_on`

**SIN depends_on:**
```
Timeline:
0s  → PostgreSQL comienza a iniciar
0s  → App comienza a conectar a BD ❌ (BD no está lista)
2s  → App falla: "Connection refused"
3s  → PostgreSQL termina de iniciar
```

**CON depends_on:**
```
Timeline:
0s  → PostgreSQL comienza a iniciar
2s  → Healthcheck: pg_isready? ✅ SÍ
2s  → App comienza a iniciar
3s  → App conecta exitosamente ✅
```

#### Healthcheck explicado

```yaml
healthcheck:
  test: ["CMD-SHELL", "pg_isready -U postgres"]
  interval: 10s
  timeout: 5s
  retries: 5
```

**¿Qué hace cada parte?**

| Opción | Valor | Significado |
|--------|-------|-------------|
| `test` | `pg_isready -U postgres` | Comando para verificar si PostgreSQL está listo |
| `interval` | `10s` | Ejecutar el test cada 10 segundos |
| `timeout` | `5s` | El test tiene 5 segundos para responder |
| `retries` | `5` | Reintentar 5 veces si falla |

**Cómo funciona `pg_isready`:**
```bash
$ pg_isready -U postgres

# Retorna:
# - 0 (éxito) si PostgreSQL está listo
# - 1 (error) si no está listo
```

**Cronología del healthcheck:**
```
10s → Intento 1: pg_isready? ❌ No
20s → Intento 2: pg_isready? ❌ No
30s → Intento 3: pg_isready? ✅ SÍ
    → Docker marca como "healthy"
    → Inicia app
```

#### Variables de entorno

```yaml
environment:
  SPRING_DATASOURCE_URL: ${SPRING_DATASOURCE_URL}
```

**¿Cómo funciona?**

1. Docker-compose lee `.env`
2. Encuentra: `SPRING_DATASOURCE_URL=jdbc:postgresql://...`
3. Reemplaza `${SPRING_DATASOURCE_URL}` con el valor
4. Pasa al contenedor como variable de entorno

```
.env:
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/vigicontrolpro

docker-compose.yml:
environment:
  SPRING_DATASOURCE_URL: ${SPRING_DATASOURCE_URL}

Contenedor recibe:
export SPRING_DATASOURCE_URL="jdbc:postgresql://postgres:5432/vigicontrolpro"
```

**¿Cómo Spring Boot lee esta variable?**

Tu `application.properties` usa el prefijo `spring.`:

```properties
spring.datasource.url=...
```

Spring Boot automaticamente busca variables de entorno que coincidan:
```
spring.datasource.url → SPRING_DATASOURCE_URL (environment)
```

---

### 🔍 Solución #3: Archivo `.env` - Gestión de secretos

**¿Por qué no hardcodear credenciales en docker-compose.yml?**

1. **Seguridad**: Las credenciales estarían en git (visible)
2. **Mantenibilidad**: Cambiar una credencial requiere editar docker-compose.yml
3. **Ambiente**: Desarrollo ≠ Staging ≠ Producción

**Mejor práctica - Estructura correcta:**

```
proyecto/
├─ .gitignore          ← Incluir: .env
├─ .env                ← Desarrollo (nunca en git)
├─ .env.example        ← Template (sí en git)
├─ docker-compose.yml  ← Referencia variables
├─ Dockerfile
└─ src/
```

**Archivo .env.example (para git):**
```env
# Copia este archivo a .env y rellena los valores

POSTGRES_DB=vigicontrolpro
POSTGRES_USER=postgres
POSTGRES_PASSWORD=CHANGE_ME

SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/vigicontrolpro
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=CHANGE_ME
```

---

## Cómo Funciona Todo Junto

### El flujo completo desde 0 hasta aplicación corriendo:

```
1. Usuario ejecuta:
   $ docker compose up --build

2. Docker lee docker-compose.yml
   ├─ Lee .env (reemplaza variables)
   └─ Identifica servicios: postgres, app

3. Servicio: postgres
   ├─ Descarga imagen: postgres:16
   ├─ Crea contenedor: vigicontrol-postgres
   ├─ Inicia PostgreSQL
   ├─ Healthcheck: pg_isready
   └─ ✅ Ready (escucha en 5432)

4. Servicio: app
   ├─ Lee: build: .
   ├─ Ejecuta Dockerfile
   │  ├─ Stage 1 (builder)
   │  │  ├─ Descarga maven:3.9.6...
   │  │  ├─ COPY pom.xml + src/
   │  │  ├─ RUN mvn clean package
   │  │  └─ ✅ JAR compilado
   │  └─ Stage 2 (runtime)
   │     ├─ Descarga eclipse-temurin:21-jre
   │     ├─ COPY JAR del stage 1
   │     └─ ✅ Imagen creada
   ├─ Crea contenedor: vigicontrol-app
   ├─ Inicia contenedor
   │  └─ Ejecuta: java -jar app.jar
   ├─ Spring Boot lee variables de entorno
   │  ├─ SPRING_DATASOURCE_URL=jdbc://postgres:5432/...
   │  ├─ SPRING_DATASOURCE_USERNAME=postgres
   │  └─ SPRING_DATASOURCE_PASSWORD=TU_CONTRASEÑA
   ├─ Spring Boot conecta a PostgreSQL
   │  └─ HikariPool: "Added connection to postgres"
   ├─ Hibernate crea tablas
   │  ├─ create table users
   │  ├─ create table incidents
   │  ├─ create table interventions
   │  └─ create table shifts
   └─ ✅ Aplicación lista (escucha en 8082)

5. Usuario accede:
   $ curl http://localhost:8082/api/...
   ✅ Funciona
```

### Diagrama de arquitectura final:

```
┌─────────────────────────────────────────────────────────┐
│ Host (Tu máquina)                                       │
│                                                         │
│  Puerto 8082 ←─────────────────────────┐               │
│  Puerto 5432 ←─────────────────────┐   │               │
│                                    │   │               │
│  ┌────────────────────────────────────────────────┐   │
│  │ Docker Network: vigicontrol-network            │   │
│  │                                                │   │
│  │  ┌──────────────────────┐  ┌──────────────┐  │   │
│  │  │ Contenedor: app      │  │ Contenedor:  │  │   │
│  │  │ vigicontrol-app      │  │ postgres     │  │   │
│  │  │                      │  │              │  │   │
│  │  │ Spring Boot          │  │ PostgreSQL   │  │   │
│  │  │ Puerto: 8082         │  │ Puerto: 5432 │  │   │
│  │  │                      │  │              │  │   │
│  │  │ Variables:           │  │ Variables:   │  │   │
│  │  │ - DATASOURCE_URL ──────→ postgres:5432│  │   │
│  │  │   postgres:5432      │  │              │  │   │
│  │  │ - USERNAME postgres  │  │ - DB: vigicontrol│   │
│  │  │ - PASSWORD TU_CONTRASEÑA    │  │ - USER: postgres│   │
│  │  │                      │  │ - PASSWORD: ...│   │
│  │  │ Aplicación:          │  │              │  │   │
│  │  │ - TOMCAT: 8082       │  │ Status: UP ✅│  │   │
│  │  │ - JPA: connected ✅  │  │              │  │   │
│  │  │ - Tablas: creadas ✅ │  │              │  │   │
│  │  │                      │  │              │  │   │
│  │  └──────────────────────┘  └──────────────┘  │   │
│  │         ↑                                     │   │
│  │         │ (Comunican internamente            │   │
│  │         │  via DNS: postgres:5432)           │   │
│  │                                                │   │
│  └────────────────────────────────────────────────┘   │
│                 ↑                   ↑                  │
│                 │                   │                  │
│        Puerto 8082 mapeo    Puerto 5432 mapeo         │
│                 │                   │                  │
│            localhost            localhost             │
│             :8082               :5432                 │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

---

## Verificación y Testing

### 🧪 Comando 1: Ver estado de contenedores

```bash
docker compose ps
```

**Output esperado:**
```
NAME                   IMAGE                   STATUS
vigicontrol-app        vigicontrol_final-app   Up 5 minutes
vigicontrol-postgres   postgres:16             Up 5 minutes (healthy)
```

**¿Qué significa?**
- `Up X minutes`: Contenedor corriendo
- `(healthy)`: Pasó el healthcheck ✅

### 🧪 Comando 2: Ver logs de la aplicación

```bash
docker compose logs app
```

**Qué buscar - Indicadores de éxito:**

✅ **Busca estas líneas:**
```
HikariPool-1 - Added connection
Database system is ready to accept connections
Tomcat started on port 8082
Started VigicontrolApplication
```

❌ **Evita estos errores:**
```
Connection refused (no conectó a BD)
Port already in use (puerto ocupado)
Compilation failure (error al compilar)
```

### 🧪 Comando 3: Verificar conectividad a BD

```bash
docker compose exec app psql -U postgres -d vigicontrolpro \
  -h postgres -c "SELECT * FROM users LIMIT 1;"
```

**¿Qué hace?**
- Se conecta a PostgreSQL desde el contenedor app
- Ejecuta una query SQL
- Si funciona = conectividad OK ✅

### 🧪 Comando 4: Ver variables de entorno en el contenedor

```bash
docker compose exec app env | grep SPRING
```

**Output esperado:**
```
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/vigicontrolpro
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=TU_CONTRASEÑA
```

### 🧪 Comando 5: Acceder a la API

```bash
# Registrar usuario
curl -X POST http://localhost:8082/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username":"admin",
    "password":"admin123",
    "role":"ROLE_ADMIN"
  }'

# Login
curl -X POST http://localhost:8082/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username":"admin",
    "password":"admin123"
  }'

# Acceder a Swagger
curl http://localhost:8082/swagger-ui.html
```

### 🧪 Comando 6: Conectar a PostgreSQL directamente

```bash
# Dentro de tu máquina (host):
psql -h localhost -U postgres -d vigicontrolpro -c "SELECT * FROM users;"
```

---

## Comandos Útiles

### 🚀 Iniciar servicios
```bash
# Construir e iniciar en background
docker compose up -d --build

# Construir e iniciar mostrando logs
docker compose up --build

# Iniciar sin reconstruir
docker compose up
```

### 🛑 Detener servicios
```bash
# Detener contenedores (preserva volúmenes)
docker compose stop

# Detener y eliminar contenedores
docker compose down

# Eliminar todo incluyendo volúmenes (⚠️ borra datos)
docker compose down -v

# Eliminar todo incluyendo imágenes
docker compose down -v --rmi all
```

### 📊 Ver información
```bash
# Ver estado actual
docker compose ps

# Ver logs en tiempo real
docker compose logs -f app

# Ver logs solo de PostgreSQL
docker compose logs postgres

# Última hora de logs
docker compose logs --tail=100

# Logs con timestamps
docker compose logs -f --timestamps
```

### 🔧 Ejecutar comandos en contenedores
```bash
# Entrar en shell bash del app
docker compose exec app bash

# Ejecutar comando en app
docker compose exec app ls -la

# Conectar a BD desde app
docker compose exec app psql -U postgres -d vigicontrolpro

# Ver variables de entorno
docker compose exec app env
```

### 🧹 Limpiar
```bash
# Eliminar contenedores e imágenes (pero mantiene código)
docker compose down

# Eliminar volúmenes de datos (⚠️ borra BD)
docker volume rm vigicontrol_final_postgres_data

# Limpiar todo lo no usado
docker system prune -a
```

### 🐛 Debugging
```bash
# Ver toda la información de un servicio
docker compose config

# Validar docker-compose.yml
docker compose config --quiet && echo "✅ Valid"

# Ver logs con más contexto
docker compose logs --follow --timestamps

# Reiniciar un servicio específico
docker compose restart app

# Rebuild solo un servicio
docker compose up -d --build app
```

---

## Resumen: Lo que aprendiste

### 📚 Conceptos clave

| Concepto | Explicación |
|----------|-------------|
| **Dockerfile** | Receta para crear imagen Docker de tu app |
| **Image** | Plantilla ejecutable (como ISO de Linux) |
| **Container** | Instancia en ejecución de una imagen |
| **docker-compose** | Orquestador de múltiples contenedores |
| **Volume** | Almacenamiento persistente para datos |
| **Network** | Red privada para comunicación entre contenedores |
| **Healthcheck** | Verifica si un servicio está listo |
| **Environment variables** | Configuración pasada a contenedores |
| **Multi-stage build** | Compilación en etapas para optimizar tamaño |
| **Service name DNS** | Containers se comunican por nombre (postgres:5432) |

### ✅ Problemas que solucionaste

1. ❌ No existía Dockerfile → ✅ Creaste uno con multi-stage
2. ❌ docker-compose incompleto → ✅ Agregaste servicio app
3. ❌ `localhost:5432` no funcionaba → ✅ Usaste `postgres:5432`
4. ❌ Credenciales hardcodeadas → ✅ Moviste a `.env`
5. ❌ App inicia antes que BD → ✅ Agregaste `depends_on` + healthcheck

### 🎯 Siguientes pasos

Ahora que lo entiendes, puedes:

1. **Modificar Dockerfile** para agregar más etapas si es necesario
2. **Cambiar variables en `.env`** sin editar código
3. **Agregar más servicios** (Redis, Nginx, etc) a docker-compose.yml
4. **Escalar** a producción agregando orquestación (Kubernetes)
5. **CI/CD** automatizar build y deploy

---

## Preguntas frecuentes

### P: ¿Por qué no funciona si cambio `postgres` a `localhost`?

**R:** Porque en Docker cada contenedor tiene su propio `localhost`. Es como si cada casa tuviera su propio "aquí". Para hablar entre casas, usan el nombre de la otra casa.

### P: ¿Cómo hago para que los datos persistan?

**R:** Los volúmenes (`volumes:`) guardan datos. Cuando haces `docker compose down -v`, eliminas los volúmenes y la BD.

### P: ¿Puedo tener credenciales diferentes en desarrollo y producción?

**R:** Sí. Crea `.env.dev` y `.env.prod`:
```bash
docker compose --env-file .env.dev up    # Desarrollo
docker compose --env-file .env.prod up   # Producción
```

### P: ¿Cómo debuggeo si algo falla?

**R:** Usa `docker compose logs -f app` para ver logs en tiempo real.

### P: ¿Puedo editar código sin reconstruir?

**R:** No con JAR compilado. Tendrías que agregar volúmenes y reiniciar la app, o usar hot-reload con Spring Boot DevTools (configuración avanzada).

---

## 📖 Recursos para seguir aprendiendo

1. **Oficial Docker**: https://docs.docker.com/
2. **Docker Compose**: https://docs.docker.com/compose/
3. **Multi-stage builds**: https://docs.docker.com/build/building/multi-stage/
4. **Spring Boot + Docker**: https://spring.io/guides/gs/spring-boot-docker/
5. **PostgreSQL en Docker**: https://hub.docker.com/_/postgres

---

**¡Felicidades! Ahora entiendes cómo funciona Docker con Spring Boot y PostgreSQL! 🎉**

