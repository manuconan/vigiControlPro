# 📚 ÍNDICE COMPLETO DE TUTORIALES

## ¿Por dónde empezar?

### ⚡ Si tienes 5 minutos
👉 Lee: **[QUICK_REFERENCE.md](./QUICK_REFERENCE.md)**
- Resumen de los 4 archivos creados
- Comandos esenciales
- Problemas y soluciones rápidas
- Cheat sheet visual

### 📖 Si tienes 30 minutos
👉 Lee en este orden:
1. **[QUICK_REFERENCE.md](./QUICK_REFERENCE.md)** (5 min) - Overview
2. **[EJEMPLOS_PRACTICOS.md](./EJEMPLOS_PRACTICOS.md)** (15 min) - Practica comandos
3. **[TUTORIAL_DOCKER.md](./TUTORIAL_DOCKER.md)** (10 min) - Conceptos clave

### 🎓 Si tienes 2 horas (RECOMENDADO)
👉 Lee en este orden:
1. **[QUICK_REFERENCE.md](./QUICK_REFERENCE.md)** (5 min)
2. **[TUTORIAL_DOCKER.md](./TUTORIAL_DOCKER.md)** (45 min) - Lee completo
3. **[EJEMPLOS_PRACTICOS.md](./EJEMPLOS_PRACTICOS.md)** (45 min) - Sigue los ejemplos
4. **[QUICK_REFERENCE.md](./QUICK_REFERENCE.md)** (5 min) - Repasa lo aprendido
5. Practica con comandos en terminal (20 min)

---

## Contenido de Cada Archivo

### 📄 QUICK_REFERENCE.md
**Tipo:** Referencia rápida
**Tiempo:** 5-10 minutos
**Contenido:**
- Los 4 archivos que creé
- Comandos esenciales
- Problemas y soluciones rápidas
- Cheat sheet visual
- Verificación final

**Cuándo usarlo:** Cuando necesitas recordar rápidamente un comando

---

### 📄 TUTORIAL_DOCKER.md
**Tipo:** Tutorial completo
**Tiempo:** 45-60 minutos (lectura detallada)
**Contenido:**
- Los problemas identificados (con ejemplos)
- Por qué eran problemas (explicación profunda)
- Cada solución detallada
- Explicación línea por línea del Dockerfile
- Explicación del docker-compose.yml
- Manejo del .env
- Cómo funciona todo junto
- Preguntas frecuentes
- Recursos para seguir aprendiendo

**Cuándo usarlo:** Cuando quieres entender profundamente cómo y por qué funcionan las cosas

**Secciones clave:**
- Sección 1: Los problemas (lee primero)
- Sección 2: Explicación detallada del Dockerfile (importante)
- Sección 3: Explicación del docker-compose.yml (importante)
- Sección 4: Cómo funciona todo junto (diagrama)
- FAQ: Respuestas a dudas comunes

---

### 📄 EJEMPLOS_PRACTICOS.md
**Tipo:** Ejemplos paso a paso
**Tiempo:** 30-45 minutos (practicando)
**Contenido:**
- Cómo debuggee los problemas (mi proceso)
- Cómo verificar que funciona (6 tests)
- Casos de error y soluciones
- Debugging avanzado (técnicas profesionales)
- Cambios comunes que harás
- Checklist de verificación
- Troubleshooting rápido

**Cuándo usarlo:** Cuando algo no funciona o quieres practicar debugging

**Secciones clave:**
- Parte 1: Mi proceso de debugging (lee para aprender)
- Parte 3: Casos de error (referencia rápida)
- Parte 5: Cambios comunes (copia-pega)
- Parte 7: Troubleshooting (cuando algo falla)

---

### 📄 Archivo: Dockerfile
**Ubicación:** `/vigicontrol_final/Dockerfile`
**Para entender:** Lee TUTORIAL_DOCKER.md sección "Solución #1"
**Líneas clave:**
- Línea 1: `FROM maven:3.9.6-eclipse-temurin-21 as builder` - Stage 1
- Línea 8: `RUN mvn clean package -DskipTests` - Compilación
- Línea 10: `FROM eclipse-temurin:21-jre` - Stage 2
- Línea 14: `COPY --from=builder` - Trae JAR del stage 1
- Línea 18: `ENTRYPOINT ["java", "-jar", "app.jar"]` - Cómo ejecutar

---

### 📄 Archivo: docker-compose.yml
**Ubicación:** `/vigicontrol_final/docker-compose.yml`
**Para entender:** Lee TUTORIAL_DOCKER.md sección "Solución #2"
**Secciones:**
```yaml
services:
  postgres:           # Base de datos
  app:                # Aplicación Spring Boot
networks:             # Red privada para comunicación
volumes:              # Almacenamiento persistente
```

---

### 📄 Archivo: .env
**Ubicación:** `/vigicontrol_final/.env`
**Para entender:** Lee TUTORIAL_DOCKER.md sección "Solución #3"
**Contiene:**
- POSTGRES_DB, POSTGRES_USER, POSTGRES_PASSWORD
- SPRING_DATASOURCE_URL, USERNAME, PASSWORD
- JWT_SECRET, JWT_EXPIRATION

**⚠️ IMPORTANTE:**
- NO meter en git
- Añadir a .gitignore
- Cambiar credenciales en producción

---

## Mapa Conceptual

```
PROBLEMA 1: Sin Dockerfile
├─ Explicación: TUTORIAL_DOCKER.md (Problema #1)
├─ Solución: TUTORIAL_DOCKER.md (Solución #1)
├─ Cómo debuggue: EJEMPLOS_PRACTICOS.md (Parte 1)
└─ Referencia rápida: QUICK_REFERENCE.md (4 Archivos que creé)

PROBLEMA 2: docker-compose incompleto
├─ Explicación: TUTORIAL_DOCKER.md (Problema #2)
├─ Solución: TUTORIAL_DOCKER.md (Solución #2)
├─ Cómo verifico: EJEMPLOS_PRACTICOS.md (Parte 2)
└─ Referencia rápida: QUICK_REFERENCE.md (Estructura final)

PROBLEMA 3: localhost:5432 no funciona
├─ Explicación: TUTORIAL_DOCKER.md (Problema #3)
├─ Solución: TUTORIAL_DOCKER.md (Solución #2, línea sobre postgres)
├─ Debugging: EJEMPLOS_PRACTICOS.md (Error: Connection refused)
└─ Referencia: QUICK_REFERENCE.md (Problemas y soluciones rápidas)

PROBLEMA 4: Sin variables de entorno
├─ Explicación: TUTORIAL_DOCKER.md (Problema #4)
├─ Solución: TUTORIAL_DOCKER.md (Solución #3)
├─ Cambios: EJEMPLOS_PRACTICOS.md (Parte 5: Cambio 1)
└─ Referencia: QUICK_REFERENCE.md (Archivo .env)
```

---

## Flujo de Aprendizaje Recomendado

### Semana 1: Conceptos (2-3 horas)

**Día 1 (30 min):**
```
1. Lee: QUICK_REFERENCE.md (5 min)
2. Lee: TUTORIAL_DOCKER.md - Sección "Los Problemas" (15 min)
3. Ejecuta: docker compose ps (5 min)
4. Anota: Qué problemas había, por qué, cómo se solucionaron
```

**Día 2 (1 hora):**
```
1. Lee: TUTORIAL_DOCKER.md - Soluciones detalladas (45 min)
2. Practica: Comandos de QUICK_REFERENCE.md (15 min)
```

**Día 3 (1 hora):**
```
1. Lee: EJEMPLOS_PRACTICOS.md - Parte 1 y 2 (30 min)
2. Practica: Debugging (30 min)
   - docker compose logs -f
   - docker compose exec app bash
   - Ver variables
```

### Semana 2: Práctica (2-3 horas)

**Día 1-2:**
```
1. Lee: EJEMPLOS_PRACTICOS.md - Parte 3 y 4 (30 min)
2. Practica: Intenta cada caso de error (1 hora)
3. Anota: Qué aprendiste de cada error
```

**Día 3:**
```
1. Lee: EJEMPLOS_PRACTICOS.md - Parte 5 y 6 (20 min)
2. Practica: Hacer cambios comunes
   - Cambiar contraseña
   - Cambiar puerto
   - Agregar variable nueva
```

**Día 4-5:**
```
1. Practica libre: Romper y arreglar
   - docker compose down -v
   - docker compose up --build
   - Ver logs
   - Debuggear cualquier "error" que inventes
```

---

## Ejercicios Prácticos

### Ejercicio 1: Entender el Dockerfile
```bash
# 1. Abre Dockerfile en editor
cat Dockerfile

# 2. Por cada línea, pregúntate:
#    "¿Qué hace esta línea?"
#    "¿Por qué es necesaria?"

# 3. Busca en TUTORIAL_DOCKER.md la explicación
# Ejemplo: Línea "FROM maven:3.9.6-eclipse-temurin-21 as builder"
# → TUTORIAL_DOCKER.md, sección "Línea 1-2"

# 4. Anota en un documento tu comprensión
```

### Ejercicio 2: Entender docker-compose.yml
```bash
# 1. Abre docker-compose.yml
cat docker-compose.yml

# 2. Identifica 3 secciones principales:
#    - services (postgres, app)
#    - networks
#    - volumes

# 3. Busca cada concepto en TUTORIAL_DOCKER.md
# Ejemplo: "depends_on"
# → TUTORIAL_DOCKER.md, sección "La magia de depends_on"

# 4. Dibuja un diagrama de cómo se comunican los servicios
```

### Ejercicio 3: Debugging básico
```bash
# 1. Ver estado
docker compose ps

# 2. Ver logs
docker compose logs --tail=20 app

# 3. Conectar a BD
docker compose exec app psql -U postgres -d vigicontrolpro -h postgres

# 4. Ver tabla
SELECT COUNT(*) FROM users;

# 5. Salir
exit
```

### Ejercicio 4: Cambiar configuración
```bash
# 1. Editar .env
vi .env
# Cambiar: POSTGRES_PASSWORD=nuevacontraseña

# 2. Aplicar cambios
docker compose down -v
docker compose up -d

# 3. Verificar
docker compose logs postgres | grep "ready"

# 4. Probar acceso con nueva contraseña
docker compose exec app psql -U postgres -d vigicontrolpro -h postgres -c "SELECT 1;"
```

### Ejercicio 5: Añadir un nuevo servicio
```bash
# 1. Leer: EJEMPLOS_PRACTICOS.md, Parte 5, Cambio 3

# 2. Agregar Redis a docker-compose.yml
# (Sigue el ejemplo)

# 3. Rebuild
docker compose up -d --build

# 4. Verificar que funciona
docker compose ps
docker compose exec app redis-cli -h redis ping
```

---

## Preguntas Clave para Verificar tu Aprendizaje

Intenta responder sin mirar los archivos:

### Básico
- [ ] ¿Qué es un Dockerfile?
- [ ] ¿Para qué sirve docker-compose.yml?
- [ ] ¿Qué es un contenedor?
- [ ] ¿Por qué "localhost" no funciona entre contenedores?

### Intermedio
- [ ] ¿Cómo usa Spring Boot las variables de entorno?
- [ ] ¿Qué es un healthcheck y por qué es importante?
- [ ] ¿Por qué se usan 2 stages en el Dockerfile?
- [ ] ¿Cómo se comunican dos contenedores dentro de Docker?

### Avanzado
- [ ] ¿Cómo funciona el volumen para persistencia de datos?
- [ ] ¿Qué pasa si `depends_on` no tiene `healthcheck`?
- [ ] ¿Cómo manejarías múltiples ambientes (dev, staging, prod)?
- [ ] ¿Qué ventajas tiene Docker-compose sobre Docker puro?

**Si respondiste más del 80% sin ver los archivos → ¡Aprendiste bien! ✅**

---

## Glosario Rápido

| Término | Explicación |
|---------|------------|
| **Image** | Plantilla para crear contenedores |
| **Container** | Instancia en ejecución de una imagen |
| **Dockerfile** | Archivo que define cómo construir una imagen |
| **docker-compose** | Herramienta para orquestar múltiples contenedores |
| **Service** | Un contenedor en docker-compose |
| **Network** | Red privada para comunicación entre contenedores |
| **Volume** | Almacenamiento persistente |
| **Healthcheck** | Verificación de si un servicio está listo |
| **ENTRYPOINT** | Comando a ejecutar al iniciar el contenedor |
| **Port mapping** | Mapeo de puertos host:container |
| **Environment variables** | Variables pasadas al contenedor |
| **Stage** | Etapa en un multi-stage build |

---

## Recursos Externos

### Documentación oficial
- Docker: https://docs.docker.com/
- Docker Compose: https://docs.docker.com/compose/
- Spring Boot + Docker: https://spring.io/guides/gs/spring-boot-docker/

### Tutoriales recomendados
- Multi-stage builds: https://docs.docker.com/build/building/multi-stage/
- Networking: https://docs.docker.com/network/
- Volumes: https://docs.docker.com/storage/volumes/

### Herramientas útiles
- Docker Desktop (GUI): https://www.docker.com/products/docker-desktop
- Docker Hub (imágenes): https://hub.docker.com/
- PlayWithDocker (práctica online): https://www.docker.com/play-with-docker

---

## Checklist: ¿Qué has aprendido?

Marca con ✅ lo que ya entiendes:

### Conceptos
- [ ] Qué es Docker y por qué se usa
- [ ] Diferencia entre imagen y contenedor
- [ ] Cómo funciona un Dockerfile
- [ ] Cómo funciona docker-compose
- [ ] Networking en Docker
- [ ] Variables de entorno

### Práctico
- [ ] Ejecutar `docker compose up/down`
- [ ] Ver logs con `docker compose logs`
- [ ] Entrar en contenedor con `exec`
- [ ] Conectar a base de datos
- [ ] Debuggear problemas
- [ ] Cambiar configuración en .env

### Avanzado
- [ ] Multi-stage builds
- [ ] Healthchecks
- [ ] Volúmenes para persistencia
- [ ] Redes personalizadas
- [ ] Variables de entorno complejas
- [ ] Escalar servicios

---

## Próximos Pasos

Una vez domines estos tutoriales:

1. **Kubernetes** - Orquestación de contenedores en producción
2. **CI/CD** - Automatizar builds y deploys con Docker
3. **Docker en la nube** - AWS ECS, Google Cloud Run, Azure Container Instances
4. **Docker seguridad** - Manejar secrets, permisos, scanning
5. **Optimización** - Reducir tamaño de imágenes, mejorar rendimiento

---

**¡Bienvenido al mundo de Docker! 🐋**

Estos tutoriales son tuyos - mantén esta carpeta de referencia y vuelve cuando necesites recordar algo.

**Última actualización:** 2026-07-09

