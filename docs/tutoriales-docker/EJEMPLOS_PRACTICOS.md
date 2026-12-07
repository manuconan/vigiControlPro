# 🔬 EJEMPLOS PRÁCTICOS: Paso a Paso

## Parte 1: Cómo yo debuggee los problemas

### Problema #1: "¿Por qué no hay Dockerfile?"

**Mi proceso:**

```bash
# 1. Busco archivos Dockerfile en el proyecto
find /home/manuel/Escritorio/PROGRAMACIÓN/vigicontrolPro -name "Dockerfile"
# Resultado: (vacío - no encontrado)

# 2. Intento hacer docker compose up
docker compose up --build
# Error: build context does not contain a Dockerfile

# 3. Conclusión: ❌ FALTA DOCKERFILE
```

**Lo que aprendiste:**
- Siempre verifica que archivos necesarios existan
- Lee los mensajes de error cuidadosamente
- `find` es tu amigo para buscar archivos

---

### Problema #2: "¿Por qué la app no conecta a BD?"

**Mi proceso:**

```bash
# 1. Leo application.properties
cat src/main/resources/application.properties

# Veo:
spring.datasource.url=jdbc:postgresql://localhost:5432/vigicontrolpro
                                      ↑
                                      Este es el problema

# 2. Pienso en cómo funciona Docker
# En Docker:
# - Contenedor 1 (app): localhost = ese contenedor
# - Contenedor 2 (postgres): localhost = ese contenedor
# No pueden hablar entre sí con localhost

# 3. Busco la solución: usar el nombre del servicio
# En docker-compose.yml:
#   postgres:           ← Este es el nombre
#     image: postgres:16

# Por lo tanto:
# jdbc:postgresql://postgres:5432/...
#                   ↑
#                   Nombre del servicio
```

**Lo que aprendiste:**
- Debugging es pensar en cómo funciona el sistema
- Leer configuraciones es crucial
- Docker tiene DNS interno para nombres de servicios

---

### Problema #3: "¿Por qué hay hardcode de contraseñas?"

**Mi proceso:**

```bash
# 1. Veo contraseñas en application.properties
grep "POSTGRES_PASSWORD" src/main/resources/application.properties
# spring.datasource.password=TU_CONTRASEÑA  ← Visible en el código

# 2. Busco mejores prácticas
# ❌ Mala práctica: hardcodear credenciales
# ✅ Buena práctica: variables de entorno

# 3. Busco si hay archivo .env
find . -name ".env"
# No encontrado

# 4. Creo .env con las variables
# y actualizo docker-compose para que las use
```

**Lo que aprendiste:**
- Nunca hardcodees secretos
- Usa variables de entorno
- `.env` debe estar en `.gitignore`

---

## Parte 2: Cómo verificar que funciona

### Test 1: ¿El Dockerfile se compiló?

```bash
# Comando:
docker compose up --build 2>&1 | grep -i "error\|fail"

# Si NO hay errores = ✅ Compiló bien
# Si hay errores = ❌ Revisar logs completos

# Ver logs completos:
docker compose logs app | tail -50

# Buscar línea de éxito:
docker compose logs app | grep "Started VigicontrolApplication"
```

**¿Qué significa cada parte?**
```
docker compose up --build
                  ↑
                  Fuerza recompilación del Dockerfile

2>&1 | grep -i "error\|fail"
       ↑           ↑
    Redirige   Busca error o fail
   stderr      (case-insensitive)
```

### Test 2: ¿Los contenedores están corriendo?

```bash
# Comando:
docker compose ps

# Salida esperada:
NAME                   IMAGE                      STATUS
vigicontrol-app        vigicontrol_final-app      Up 5 minutes
vigicontrol-postgres   postgres:16                Up 5 minutes (healthy)

# ¿Qué significa?
# - Up X minutes: ✅ Contenedor corriendo
# - (healthy): ✅ Pasó healthcheck
# - Exited: ❌ Contenedor se apagó
# - Unhealthy: ❌ Healthcheck falló
```

### Test 3: ¿La BD está lista?

```bash
# Comando directo:
docker compose logs postgres | grep "ready to accept"

# Output esperado:
database system is ready to accept connections

# Alternativa - Conectarse:
docker compose exec app pg_isready -U postgres -h postgres
# Output: accepting connections
```

**¿Qué significa?**
```
pg_isready = comando para verificar si PostgreSQL está listo
-U postgres = usuario
-h postgres = host (nombre del servicio)

Output: accepting connections = ✅ BD lista
Output: rejecting connections = ❌ BD no lista
```

### Test 4: ¿La app está conectada a BD?

```bash
# Buscar en logs:
docker compose logs app | grep "HikariPool"

# Salida esperada:
HikariPool-1 - Adding...
HikariPool-1 - Added connection

# Significa:
HikariPool = pool de conexiones
Added connection = ✅ Conectó exitosamente
```

### Test 5: ¿Las tablas se crearon?

```bash
# Comando:
docker compose exec app psql -U postgres -d vigicontrolpro \
  -h postgres -c "\dt"

# Output esperado:
           List of relations
 Schema | Name          | Type  | Owner
--------+---------------+-------+----------
 public | incidents     | table | postgres
 public | interventions | table | postgres
 public | shifts        | table | postgres
 public | users         | table | postgres

# Significa:
✅ Todas las tablas creadas exitosamente
```

**Desglose del comando:**
```bash
docker compose exec app
                        ↑ Ejecutar en contenedor app

psql
    ↑ PostgreSQL client

-U postgres
  ↑ Usuario

-d vigicontrolpro
  ↑ Base de datos

-h postgres
  ↑ Host (nombre del servicio en Docker)

-c "\dt"
  ↑ Comando: List tables (\dt)
```

### Test 6: ¿La API responde?

```bash
# Test registro:
curl -X POST http://localhost:8082/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username":"testuser",
    "password":"testpass123",
    "role":"ROLE_VIGILANTE"
  }'

# Output esperado:
{
  "message": "User registered successfully",
  "user": {...}
}

# Test login:
curl -X POST http://localhost:8082/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username":"testuser",
    "password":"testpass123"
  }'

# Output esperado:
{
  "token": "eyJhbGc...",
  "username": "testuser",
  ...
}
```

---

## Parte 3: Casos de error y soluciones

### Error: "Port already in use"

```
Error: Bind for 0.0.0.0:8082 failed: port is already allocated
```

**¿Qué significa?**
- Puerto 8082 ya está siendo usado

**Soluciones:**

```bash
# Opción 1: Ver qué usa el puerto
lsof -i :8082

# Opción 2: Detener el proceso anterior
docker compose down

# Opción 3: Cambiar puerto en docker-compose.yml
# Cambiar:
ports:
  - "8082:8082"

# A:
ports:
  - "8083:8082"   # Externo:Interno
  #  ↑
  #  Nuevo puerto externo
```

### Error: "Connection refused"

```
org.postgresql.util.PSQLException: Connection to postgres:5432 refused.
```

**¿Qué significa?**
- App intenta conectar a postgres pero falla

**Causas y soluciones:**

```bash
# Causa 1: PostgreSQL aún no está listo
# Solución: Esperar o revisar healthcheck
docker compose logs postgres

# Causa 2: docker-compose.yml usa "localhost" en lugar de "postgres"
# Solución: Cambiar a nombre del servicio
# ANTES:  SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/...
# DESPUÉS: SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/...

# Causa 3: Contraseña incorrecta
# Solución: Verificar .env
cat .env | grep POSTGRES_PASSWORD
```

### Error: "Compilation failed"

```
[ERROR] COMPILATION ERROR
[ERROR] /app/src/main/java/...
```

**¿Qué significa?**
- El código Java no compila

**Soluciones:**

```bash
# 1. Ver error completo
docker compose logs app 2>&1 | grep -A 5 "COMPILATION ERROR"

# 2. Posibles causas:
# - Dependencia faltante en pom.xml
# - Error de sintaxis en código
# - Versión Java incompatible

# 3. Revisar archivo específico en host
cat src/main/java/com/manuel/vigicontrol/MiClase.java

# 4. Corregir localmente
# (editar archivo)

# 5. Reconstruir
docker compose up --build
```

### Error: "No such service"

```
ERROR: Service 'app' not found
```

**¿Qué significa?**
- docker-compose.yml no tiene ese servicio

**Soluciones:**

```bash
# 1. Ver servicios disponibles
docker compose config | grep "services:" -A 20

# 2. Verificar nombre exacto
# En docker-compose.yml:
services:
  postgres:    ← Nombre correcto
  app:         ← Nombre correcto

# 3. Usar nombre exacto en comandos
docker compose exec postgres bash  ← Correcto
docker compose exec db bash        ← ❌ Incorrecto
```

---

## Parte 4: Debugging avanzado

### Técnica 1: Entrar en contenedor en vivo

```bash
# Entrar en bash del contenedor app
docker compose exec app bash

# Ahora estás dentro del contenedor
# Puedes explorar:

# Ver archivos
ls -la /app/
# app.jar

# Ver variables de entorno
env | grep SPRING

# Ver procesos
ps aux

# Conectar a BD desde dentro
psql -U postgres -d vigicontrolpro -h postgres -c "SELECT COUNT(*) FROM users;"

# Salir
exit
```

### Técnica 2: Ver logs con contexto

```bash
# Logs de PostgreSQL con timestamps
docker compose logs postgres --timestamps

# Logs de app con timestamps y últimas 100 líneas
docker compose logs app --timestamps --tail=100

# Logs en vivo (sigue los nuevos)
docker compose logs -f app

# Logs de error solo
docker compose logs app 2>&1 | grep -i error
```

### Técnica 3: Inspeccionar variables de entorno

```bash
# Ver TODAS las variables en app
docker compose exec app env

# Ver solo SPRING
docker compose exec app env | grep SPRING

# Ver valor específico
docker compose exec app printenv SPRING_DATASOURCE_URL
# Output: jdbc:postgresql://postgres:5432/vigicontrolpro
```

### Técnica 4: Verificar red interna

```bash
# Ver la red de Docker
docker network ls

# Inspeccionar la red vigicontrol
docker network inspect vigicontrol_final_vigicontrol-network

# Ver servicios conectados:
{
  "Containers": {
    "app_id": {
      "Name": "vigicontrol-app",
      "IPv4Address": "172.18.0.3/16"
    },
    "postgres_id": {
      "Name": "vigicontrol-postgres",
      "IPv4Address": "172.18.0.2/16"
    }
  }
}

# Significa:
# - Ambos contenedores están en la misma red
# - Pueden comunicarse internamente
# - DNS resuelve nombres a IPs
```

### Técnica 5: Verificar puertos

```bash
# Ver puertos mapeados
docker compose ps

# Output:
PORTS
0.0.0.0:8082->8082/tcp
0.0.0.0:5432->5432/tcp

# Significa:
# Host:8082 → Contenedor:8082 (app)
# Host:5432 → Contenedor:5432 (postgres)
```

---

## Parte 5: Cambios comunes que harás

### Cambio 1: Actualizar contraseña

```bash
# 1. Editar .env
vi .env

# Cambiar:
POSTGRES_PASSWORD=TU_CONTRASEÑA
# A:
POSTGRES_PASSWORD=nuevacontraseña123

# 2. Recrear contenedores (elimina datos previos)
docker compose down -v
docker compose up -d

# 3. Verificar
docker compose logs postgres | grep "ready to accept"
```

### Cambio 2: Cambiar puerto de la aplicación

```bash
# 1. En docker-compose.yml, cambiar:
app:
  ports:
    - "8082:8082"   # Externo:Interno

# A:
app:
  ports:
    - "9000:8082"   # Nuevo puerto externo

# 2. Reconstruir
docker compose up -d

# 3. Acceder en http://localhost:9000
```

### Cambio 3: Agregar nuevo servicio (ej: Redis)

```yaml
# Agregar a docker-compose.yml:

services:
  postgres:
    # ... existing config

  app:
    # ... existing config
    environment:
      # ... existing vars
      REDIS_HOST: redis
      REDIS_PORT: 6379

  redis:                    # ← Nuevo servicio
    image: redis:7-alpine
    container_name: vigicontrol-redis
    ports:
      - "6379:6379"
    networks:
      - vigicontrol-network

networks:
  vigicontrol-network:
    driver: bridge

volumes:
  postgres_data:
```

**Luego:**
```bash
# Reconstruir
docker compose up -d

# Verificar que funciona
docker compose exec app redis-cli -h redis ping
# Output: PONG ✅
```

### Cambio 4: Escalar a múltiples instancias

```bash
# Correr 3 instancias de app (para load balancing)
docker compose up -d --scale app=3

# Verificar
docker compose ps
# Verás:
# vigicontrol-app-1
# vigicontrol-app-2
# vigicontrol-app-3

# Solo 1 PostgreSQL (necesita una sola instancia)
# vigicontrol-postgres-1
```

---

## Parte 6: Checklist de verificación

Usa este checklist cada vez que hagas cambios:

```
□ docker-compose.yml es válido
  Command: docker compose config --quiet && echo "✅ Valid"

□ Dockerfile compila sin errores
  Command: docker compose build

□ Contenedores están running
  Command: docker compose ps

□ PostgreSQL está healthy
  Command: docker compose logs postgres | grep "ready to accept"

□ App conectó a BD
  Command: docker compose logs app | grep "HikariPool-1 - Added"

□ Tablas existen
  Command: docker compose exec app psql -U postgres -d vigicontrolpro -h postgres -c "\dt"

□ API responde
  Command: curl -s http://localhost:8082/api/auth/login

□ No hay errores en logs
  Command: docker compose logs --all | grep -i error

□ Variables de entorno correctas
  Command: docker compose exec app env | grep SPRING
```

---

## Parte 7: Troubleshooting rápido

Si algo no funciona, ejecuta esto en orden:

```bash
# 1. Limpieza
docker compose down -v

# 2. Rebuild
docker compose up --build -d

# 3. Esperar 10 segundos
sleep 10

# 4. Revisar estado
docker compose ps

# 5. Ver logs
docker compose logs --tail=50

# 6. Test manual
docker compose exec app bash
# Dentro:
psql -U postgres -d vigicontrolpro -h postgres -c "SELECT COUNT(*) FROM users;"
exit

# 7. Test API
curl http://localhost:8082/api/auth/register
```

Si aún falla, guarda los logs:
```bash
docker compose logs > debug.log
# Comparte debug.log para ayuda
```

---

**¡Ya sabes cómo debuggear Docker! 🎓**

