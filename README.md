# VigiControl Pro

[![CI](https://github.com/manuconan/vigiControlPro/actions/workflows/ci.yml/badge.svg)](https://github.com/manuconan/vigiControlPro/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F)
![React 18](https://img.shields.io/badge/React-18-61DAFB)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791)
[![Licencia MIT](https://img.shields.io/badge/licencia-MIT-blue)](LICENSE)

Aplicación web para gestionar la vigilancia de un centro comercial o una gran superficie (tipo bricolaje): usuarios, turnos, incidencias e intervenciones, y el control diario del puesto: llaves, arneses y EPIs, contratas y visitas, objetos perdidos, libro de relevo, rondas, hurtos, protección contra incendios y avisos a mantenimiento.

**Backend:** Java 21 · Spring Boot 3.5 · Spring Security + JWT · JPA/Hibernate · PostgreSQL 16 · Flyway · Swagger (springdoc)
**Frontend:** React 18 · TypeScript · Vite · Tailwind CSS · TanStack Query · React Router
**Despliegue:** Docker Compose (PostgreSQL + API + nginx) · Versión de escritorio para Windows (sin instalar nada)

> Proyecto nacido de una necesidad real: el día a día de un puesto de seguridad en una tienda de bricolaje, donde todo se apuntaba en papel. Todos los datos de las capturas son ficticios.

## Capturas

| Panel | Análisis de hurtos |
|---|---|
| ![Panel principal con avisos y gráfica de incidencias](docs/capturas/panel.png) | ![Análisis por sección, sitios de blísteres, perfil y horas](docs/capturas/analisis-hurtos.png) |
| **Llaves y EPIs** | **Registro de hurto con perfil observable** |
| ![Llaves y EPIs entregados](docs/capturas/llaves.png) | ![Formulario de hurto](docs/capturas/formulario-hurto.png) |

## Qué hay detrás

- **API REST con Spring Boot 3 / Java 21**: 15 módulos, validación con Bean Validation, errores homogéneos (`{status, message}`), paginación, filtros dinámicos con JPA Specifications y ordenación con lista blanca de campos.
- **Seguridad**: JWT sin estado, contraseñas con BCrypt y tres roles (administrador, supervisor, vigilante) comprobados en el servidor con `@PreAuthorize`.
- **Base de datos versionada**: PostgreSQL con migraciones Flyway (V1→V5) y `ddl-auto=validate`; las reglas de negocio importantes también están en la base de datos (`CHECK`, índices únicos parciales del tipo «solo un préstamo abierto por llave»).
- **Pruebas**: 45 tests de integración contra un PostgreSQL real embebido, incluida la migración de una base de datos antigua a la versión actual. CI con GitHub Actions.
- **Frontend React + TypeScript**: estado del servidor con TanStack Query, filtros en la URL (se pueden compartir y sobreviven a recargar), gráficas propias sin librerías y diseño adaptable.
- **Despliegue en dos sabores**: Docker Compose (PostgreSQL + API + nginx) y un **ejecutable portable para Windows** hecho con `jpackage`/`jlink` que incluye Java y PostgreSQL, pensado para el PC de un puesto de seguridad sin permisos de administrador ni internet.
- **Protección de datos desde el diseño**: el análisis de hurtos solo recoge rasgos observables y forma de actuar; **no** guarda nacionalidad ni origen (RGPD art. 9, Ley 15/2022).

Para enseñar la aplicación con datos inventados: arráncala vacía y ejecuta `scripts\datos-demo.ps1 -Url http://localhost:8082` (pide la contraseña de `admin`).

## Arranque rápido (Docker)

```bash
cp .env.example .env      # rellena contraseñas, JWT_SECRET y ADMIN_PASSWORD
docker compose up -d --build
```

- Aplicación web: http://localhost:5173
- API: http://localhost:8082
- Swagger UI: http://localhost:8082/swagger-ui/index.html

Al arrancar por primera vez se crea el **administrador inicial** con `ADMIN_USERNAME` / `ADMIN_PASSWORD`.

En Docker, nginx sirve el frontend compilado y reenvía `/api/*` al backend, así que el navegador solo habla con un origen (no hace falta CORS).

## Versión de escritorio para Windows

Un único paquete que lleva **todo dentro**: Java, PostgreSQL, la API y la web. En el ordenador de destino no hay que instalar nada (ni Java, ni PostgreSQL, ni Docker, ni Node).

### Usarla

1. Descomprime `VigiControlPro-<versión>-windows-portable.zip` donde quieras (escritorio, `C:\VigiControl`, un USB…).
2. Abre **`VigiControl Pro.exe`**. Aparece una pequeña ventana de control y, en unos segundos, se abre el navegador.
3. La primera vez se crea la base de datos y el usuario `admin` con una **contraseña aleatoria**, que se muestra en la ventana (botón *Copiar*) y se guarda en `PRIMER-ACCESO.txt`. Cámbiala al entrar y borra ese archivo.
4. Para cerrar: botón **Detener y salir** (o cerrar la ventana). Si se cierra de golpe (apagón, Administrador de tareas) no pasa nada: al volver a abrirla se recupera sola.

> **Si Windows bloquea el .exe** ("Control inteligente de aplicaciones" de Windows 11 o SmartScreen bloquean los programas sin firma digital), abre **`Abrir VigiControl Pro (alternativo).cmd`**, que está en la misma carpeta: hace lo mismo usando el Java incluido, que sí está firmado. La solución definitiva es firmar el ejecutable con un certificado de firma de código.

| | |
|---|---|
| Datos, configuración y logs | `%LOCALAPPDATA%\VigiControlPro` (`db\`, `logs\`, `config.properties`) |
| Dirección | http://localhost:8082 (si el puerto está ocupado usa otro libre y lo muestra en la ventana) |
| Copia de seguridad | Con la aplicación cerrada, copia la carpeta `%LOCALAPPDATA%\VigiControlPro` |
| Acceso desde otros equipos de la red | En `config.properties` cambia `server.address=127.0.0.1` por `0.0.0.0` y abre el puerto en el firewall |
| Dos clics seguidos | Solo se ejecuta una instancia: la segunda abre el navegador y termina |

### Generarla (solo en el equipo de desarrollo)

Necesita **JDK 21 o superior** (trae `jpackage`) y **Node.js 20 o superior**:

```powershell
powershell -ExecutionPolicy Bypass -File .\empaquetar-windows.ps1
```

El script compila la web, prepara PostgreSQL (añade las DLL de Visual C++ que necesita y que muchos Windows no traen), compila el JAR con el perfil Maven `desktop` y crea el ejecutable con `jpackage` (incluye un Java reducido con `jlink`). Resultado en `build\desktop\`:

- `dist\VigiControl Pro\` — la aplicación (~150 MB)
- `VigiControlPro-<versión>-windows-portable.zip` — lo que se reparte

Con `-Instalador` genera además un instalador `.exe` clásico (menú Inicio, acceso directo, desinstalar desde *Configuración*); necesita [WiX Toolset](https://wixtoolset.org). Con `-Version 1.1.0` cambia la versión; un instalador nuevo actualiza al anterior conservando los datos.

El código propio de esta versión está separado en `src/desktop/` (lanzador, ventana de control, PostgreSQL integrado y rutas de la web) y solo se compila con `-Pdesktop`: el JAR normal y la imagen Docker no cambian.

## Probar en local sin instalar nada (modo demo)

Arranca el backend con un PostgreSQL embebido y datos de ejemplo (no necesita Docker ni PostgreSQL):

```bash
./mvnw spring-boot:test-run -Dspring-boot.run.main-class=com.manuel.vigicontrol.DevApplication
```

Y en otra terminal el frontend (Node 20 o superior):

```bash
cd frontend
npm install
npm run dev               # http://localhost:5173
```

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `Admin12345` | Administrador |
| `supervisor` | `Supervisor123` | Supervisor |
| `vigilante1`, `vigilante2` | `Vigilante123` | Vigilante |
| `vigilante3` | `Vigilante123` | Vigilante (desactivado: no puede entrar) |

Los datos demo (36 incidencias del último mes, intervenciones y turnos de ±7 días) se crean al arrancar y se pierden al pararlo. `DevApplication` y `DemoDataLoader` están en `src/test`: **no forman parte del JAR de producción**.

## Arranque local (IDE)

1. PostgreSQL en `localhost:5432` con la base de datos `vigicontrolpro`.
2. `cp application-local.properties.example application-local.properties` y rellénalo.
3. Ejecuta `VigicontrolApplication` (o `./mvnw spring-boot:run`).
4. Frontend: `cd frontend && npm install && npm run dev`. Vite reenvía `/api/*` a `http://localhost:8082` (cámbialo con la variable `VITE_BACKEND_URL`).

`.env` y `application-local.properties` están en `.gitignore`: **nunca subas secretos al repositorio**.

## Frontend

| Pantalla | Quién la ve | Qué permite |
|---|---|---|
| Panel | todos | Incidencias activas, críticas y de hoy; gráfica diaria (7/14/30 días); zonas con más incidencias; últimas incidencias; mis próximos turnos |
| Incidencias | todos | Buscar, filtrar (estado, prioridad, tipo, zona, fechas, "solo las mías"), ordenar y registrar |
| Detalle de incidencia | todos | Ver e intervenir; supervisores y admin cambian estado, editan y borran |
| Intervenciones | todos | Listado global con filtros y enlace a su incidencia |
| Mis turnos | todos | Próximos turnos e historial |
| Planificación de turnos | supervisor, admin | Crear, editar, iniciar/finalizar/cancelar turnos de cualquier persona |
| Usuarios | admin | Altas, cambio de rol, activar/desactivar, cambio de contraseña y bajas |

- Los filtros, la página y el orden se guardan en la URL: un listado filtrado se puede recargar o compartir.
- Los botones solo aparecen si el usuario tiene permiso, pero **quien decide siempre es el backend** (un 403/409 se muestra como aviso).
- Si el token caduca o el usuario es desactivado, la aplicación vuelve al login automáticamente.

```
frontend/src
├── api/          cliente HTTP (fetch + JWT), endpoints y tipos de los DTO
├── auth/         contexto de sesión y rutas protegidas por rol
├── components/   layout, filtros y componentes de interfaz (botones, tablas, modales…)
├── lib/          textos en castellano, formato de fechas, hooks de listados y mutaciones
└── pages/        una carpeta por pantalla
```

Comandos: `npm run dev` (desarrollo), `npm run build` (comprueba tipos y compila en `dist/`), `npm run typecheck`.

## Variables de configuración

| Variable | Obligatoria | Descripción |
|---|---|---|
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | sí | Conexión a PostgreSQL |
| `JWT_SECRET` | sí | Mínimo 32 caracteres. La app no arranca sin él |
| `JWT_EXPIRATION` | no | Milisegundos (por defecto 24 h) |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | primera vez | Admin inicial si no existe ninguno |
| `CORS_ALLOWED_ORIGINS` | no | Orígenes del frontend, separados por comas (solo si el frontend llama a la API desde otro dominio) |

## Modelo de datos

```mermaid
erDiagram
    USERS ||--o{ INCIDENTS : registra
    USERS ||--o{ INTERVENTIONS : realiza
    USERS ||--o{ SHIFTS : "tiene asignados"
    INCIDENTS ||--o{ INTERVENTIONS : contiene

    USERS {
        bigint id PK
        varchar username UK
        varchar password "BCrypt"
        varchar role "ROLE_ADMIN | ROLE_SUPERVISOR | ROLE_VIGILANTE"
        boolean enabled
        timestamp created_at
    }
    INCIDENTS {
        bigint id PK
        varchar description "max 500"
        varchar type "IncidentType"
        varchar priority "BAJA | MEDIA | ALTA | CRITICA"
        varchar zone "StoreZone"
        varchar status "ABIERTA | EN_CURSO | RESUELTA | CERRADA"
        bigint user_id FK
        timestamp created_at
        timestamp updated_at
    }
    INTERVENTIONS {
        bigint id PK
        bigint incident_id FK
        bigint user_id FK
        varchar description "max 255"
        varchar type
        varchar status "ABIERTA | EN_CURSO | FINALIZADA | CANCELADA"
        timestamp created_at
        timestamp updated_at
    }
    SHIFTS {
        bigint id PK
        bigint user_id FK
        varchar shift_type
        varchar zone "StoreZone"
        timestamp start_time
        timestamp end_time "mayor que start_time"
        varchar status "PROGRAMADO | EN_CURSO | FINALIZADO | CANCELADO"
        timestamp created_at
    }
```

Los valores permitidos de cada enum están protegidos también en la base de datos con restricciones `CHECK` (migración V2). La versión para dbdiagram.io está en `docs/modelo-relacional.dbml`.

En `docs/tutoriales-docker/` están las notas de estudio sobre la puesta en marcha con Docker.

## Roles y permisos

| Recurso | VIGILANTE | SUPERVISOR | ADMIN |
|---|---|---|---|
| `POST /auth/login`, `GET /auth/me` | ✔ | ✔ | ✔ |
| Incidencias: ver y crear, estadísticas (`GET /incidents/stats`) | ✔ | ✔ | ✔ |
| Incidencias: editar, cambiar estado, borrar | | ✔ | ✔ |
| Intervenciones: ver y crear | ✔ | ✔ | ✔ |
| Intervenciones: editar / cambiar estado | solo las suyas | ✔ | ✔ |
| Intervenciones: borrar | | | ✔ |
| Turnos: `GET /shifts/me` | ✔ | ✔ | ✔ |
| Turnos: planificar (CRUD) | | ✔ | ✔ (borrar solo ADMIN) |
| Usuarios (CRUD) | | | ✔ |
| Fichero de trabajadores de contratas: alta, edición, baja | | | ✔ |
| Fichero de contratas: búsqueda rápida para registrar la entrada | ✔ | ✔ | ✔ |
| Casos de denuncias: ver, registrar, subir fotos | con permiso | con permiso | ✔ |
| Casos de denuncias: borrar casos y fotos | | | ✔ |

**No hay registro público**: todas las cuentas las crea un ADMIN en `POST /users`. En una aplicación que guarda DNIs y fotos, nadie debe poder darse de alta a sí mismo.

El acceso a **casos de denuncias** es un permiso individual (`complaintsAccess`) que concede o retira el ADMIN desde Usuarios. Se comprueba en cada petición contra la base de datos (`@PreAuthorize("@complaintAccess.allowed()")`), así que retirarlo surte efecto al momento aunque el usuario tenga la sesión abierta.

## Módulos de control del puesto

Pensados para el día a día de la vigilancia en una tienda grande. Todos los roles pueden registrar movimientos; dar de alta inventario y borrar queda para SUPERVISOR/ADMIN.

| Módulo (pantalla) | API | Qué controla | Reglas |
|---|---|---|---|
| **Llaves** (`/llaves`) y **Arneses y EPIs** (`/epis`) | `/assets`, `/assets/{id}/loans`, `/asset-loans` | Inventario, quién se lleva cada cosa, cuándo y hasta cuándo; historial de entregas y devoluciones | Una entrega abierta por elemento (índice único). No se entrega un EPI caducado o con la revisión vencida. Si se devuelve **dañado** pasa a «No apto». No se borra lo que tiene historial: se da de baja |
| **Contratas y visitas** (`/visitas`) | `/visits`, `/visits/{id}/exit` | Entradas y salidas, quién está dentro ahora, tarjeta y matrícula. La entrada se puede registrar eligiendo al trabajador del fichero por nombre o DNI | Una tarjeta no se puede dar a dos personas que estén dentro a la vez. La misma persona no puede estar dentro dos veces. La salida se registra una sola vez. **Cierre automático**: lo que se quedó abierto de días anteriores se marca como «Salida no registrada» (el día cambia a las 5:00, configurable con `VISITS_CHANGE_HOUR`); no se inventa una hora de salida |
| **Fichero de contratas** (`/trabajadores`, solo ADMIN) | `/contractor-workers`, `/contractor-workers/lookup` | Trabajadores habituales de cada contrata: nombre, DNI/NIE, empresa | El DNI se guarda normalizado (sin puntos ni guion) y es único. Con entradas registradas no se borra: se da de baja |
| **Casos de denuncias** (`/denuncias`, acceso restringido) | `/complaint-cases`, `/complaint-cases/{id}/photos` | Nº de caso, hechos, importe, persona, reincidencia y fotos | Nº de caso único. Avisa de casos anteriores con el mismo documento. Fotos JPG/PNG/WEBP de hasta 5 MB, reconocidas por su contenido y servidas solo con token y sin caché |
| **Objetos perdidos** (`/objetos-perdidos`) | `/lost-items`, `/lost-items/{id}/resolve` | Hallazgo, dónde se guarda y cómo se cierra (entregado, Ayuntamiento, desechado) | Para entregarlo al dueño hacen falta nombre y documento. Aviso a los 30 días en custodia |
| **Libro de relevo** (`/relevo`) | `/handover-notes`, `/{id}/read`, `/read-all` | Novedades entre turnos y quién las ha leído | Las importantes se destacan. Solo borra el autor o un supervisor |
| **Rondas** (`/rondas`) | `/patrol-points`, `/patrols`, `/patrols/current`, `/{id}/checks`, `/{id}/finish` | Puntos de control y rondas con su resultado punto a punto | Una ronda en curso por vigilante. Al terminar queda COMPLETADA o INCOMPLETA según los puntos revisados |
| **Hurtos y retenciones** (`/hurtos`) | `/thefts`, `/thefts/stats?days=30`, `/thefts/analysis?days=90`, `/packaging-finds` | Productos, sección, valor recuperado y perdido, retención, aviso a policía y nº de denuncia; perfil observable del autor (sexo, edad aproximada, nº de personas, método, reincidente); blísteres y envoltorios encontrados (sitio, zona, sección) | Importes ≥ 0 con 2 decimales. Análisis por sección, sitios de envoltorios, perfil, hora y día de la semana. **No** se recogen nacionalidad ni origen (RGPD art. 9 y Ley 15/2022) |
| **Contra incendios** (`/contra-incendios`) | `/fire-equipment`, `/{id}/checks` | Extintores, BIEs, salidas, puertas cortafuegos…: comprobación mensual y revisión oficial | Aviso si no se ha comprobado en 30 días, si la última comprobación tuvo deficiencia o si la revisión oficial está vencida |
| **Avisos a mantenimiento** (`/mantenimiento`) | `/maintenance-requests`, `/recipients`, `/{id}/status` | Cada correo enviado a mantenimiento: tema, a quién, cuándo y cómo va | Estados PENDIENTE → EN_PROCESO → RESUELTO. Botón para abrir el correo ya escrito en Outlook |

`GET /alerts` resume en una llamada todo lo que requiere atención (llaves y EPIs fuera o con retraso, EPIs no aptos, personas dentro, objetos con más de 30 días, novedades sin leer, avisos abiertos, equipos contra incendios pendientes…). Lo usan el panel de inicio y los contadores rojos del menú.

## Estados

```
Incidencia:    ABIERTA → EN_CURSO → RESUELTA → CERRADA   (se puede reabrir)
Intervención:  ABIERTA → EN_CURSO → FINALIZADA | CANCELADA
Turno:         PROGRAMADO → EN_CURSO → FINALIZADO,  PROGRAMADO → CANCELADO
```

Para cambiar el estado: `PATCH /{recurso}/{id}/status` con `{"status": "EN_CURSO"}`. Un cambio no permitido devuelve **409**.

## Listados: paginación, filtros y orden

Todos los `GET` de listado (`/incidents`, `/interventions`, `/shifts`, `/shifts/me`, `/users`) son paginados:

```
GET /incidents?status=ABIERTA&status=EN_CURSO&priority=CRITICA&zone=CAJAS&from=2026-12-01&to=2026-12-31&q=puerta&page=0&size=20&sort=createdAt,desc
```

```json
{ "content": [ ... ], "page": 0, "size": 20, "totalElements": 57, "totalPages": 3, "first": true, "last": false }
```

- `page` empieza en 0; `size` por defecto 20 y máximo 100.
- Los filtros se combinan con AND; un filtro repetido (`status=A&status=B`) funciona como OR.
- `from` / `to` son días (`yyyy-MM-dd`), ambos incluidos.
- `q` busca texto (sin distinguir mayúsculas) en la descripción, o en el nombre de usuario en `/users`.

| Listado | Filtros | Ordenar por | Orden por defecto |
|---|---|---|---|
| `/incidents` | `status`*, `priority`*, `type`, `zone`, `reportedBy`, `q`, `from`, `to` | `id, createdAt, updatedAt, status, type, zone` | `createdAt,desc` |
| `/interventions` | `incidentId`, `status`*, `username`, `q`, `from`, `to` | `id, createdAt, updatedAt, status` | `createdAt,desc` |
| `/shifts`, `/shifts/me` | `userId`, `status`*, `zone`, `from`, `to` (fecha de inicio) | `id, startTime, endTime, createdAt, status, zone` | `startTime,desc` |
| `/users` | `role`, `enabled`, `q` | `id, username, role, enabled, createdAt` | `username,asc` |
| `/assets` | `group` (LLAVES/EPIS), `category`*, `status`*, `zone`, `q`, `attention` | `code, name, category, status, zone, nextInspection, expiryDate` | `code,asc` |
| `/asset-loans` | `group`, `assetId`, `open`, `overdue`, `q`, `from`, `to` | `deliveredAt, dueAt, returnedAt, holderName` | `deliveredAt,desc` |
| `/visits` | `inside`, `type`*, `q`, `from`, `to` | `enteredAt, exitedAt, visitorName, company, visitorType` | `enteredAt,desc` |
| `/lost-items` | `status`*, `category`, `zone`, `q`, `longInCustody`, `from`, `to` | `foundAt, category, status, foundZone, resolvedAt` | `foundAt,desc` |
| `/handover-notes` | `unread`, `important`, `q`, `from`, `to` | `createdAt, important` | `createdAt,desc` |
| `/patrols` | `userId`, `status`*, `withAnomalies`, `from`, `to` | `startedAt, finishedAt, status` | `startedAt,desc` |
| `/thefts` | `zone`, `section`*, `detained`, `policeNotified`, `q`, `from`, `to` | `occurredAt, zone, recoveredValue, lostValue` | `occurredAt,desc` |
| `/packaging-finds` | `zone`, `section`*, `q`, `from`, `to` | `foundAt, zone, section, quantity, estimatedValue` | `foundAt,desc` |
| `/fire-equipment` | `type`*, `zone`, `active`, `q`, `attention` | `code, type, zone, location, nextReview` | `code,asc` |
| `/maintenance-requests` | `status`*, `incidentId`, `zone`, `q`, `from`, `to` | `sentAt, status, recipient, subject, updatedAt` | `sentAt,desc` |

\* admite varios valores. Un campo de orden no permitido, un valor de enum inexistente, una fecha mal escrita o `from > to` devuelven **400**.

### Estadísticas del panel

`GET /incidents/stats?days=14` devuelve en una sola llamada los totales (`total`, `active`, `criticalActive`, `today`), el recuento por estado, las activas por prioridad, las zonas con más incidencias y la serie diaria de los últimos `days` días (1-90; los días sin incidencias aparecen con 0). Se calcula con consultas `GROUP BY`, sin cargar las incidencias en memoria.

## Reglas de negocio

- Un turno se asigna a un usuario (`userId`), con fin posterior al inicio y sin solaparse con otro turno suyo.
- Solo se editan turnos en estado `PROGRAMADO`.
- No se registran intervenciones en incidencias `CERRADA`.
- Las incidencias con intervenciones y los usuarios con histórico no se borran: se cierran o se desactivan.
- Un usuario desactivado deja de poder usar su token al momento.

## Errores

Todas las respuestas de error tienen el formato `{"status": 404, "message": "...", "data": null}`.

| Código | Cuándo |
|---|---|
| 400 | Validación, JSON mal formado, valor de enum inexistente |
| 401 | Sin token, token inválido o credenciales incorrectas |
| 403 | Autenticado pero sin permisos |
| 404 | Recurso no encontrado |
| 409 | Duplicado, transición de estado no permitida, solapamiento, registro en uso |

## Base de datos y migraciones (Flyway)

El esquema se gestiona con **Flyway**, con los scripts de `src/main/resources/db/migration`. Hibernate ya no crea ni modifica tablas: arranca en modo `validate` y se detiene si las entidades no coinciden con la base de datos.

| Versión | Contenido |
|---|---|
| `V1__esquema_inicial` | Tablas `users`, `incidents`, `interventions` y `shifts` |
| `V2__restricciones_estados_e_indices` | Limpieza de estados heredados, `username` único, `NOT NULL`, `CHECK` de enums y rango de turnos, índices para los filtros |
| `V3__ampliar_descripcion_incidencias` | Descripción de incidencia de 100 a 500 caracteres |
| `V4__modulos_de_control` | Llaves/EPIs y préstamos, objetos perdidos, visitas, avisos a mantenimiento, libro de relevo, rondas, hurtos y contra incendios (con `CHECK` e índices únicos parciales para las reglas de «solo uno abierto») |
| `V5__analisis_de_hurtos` | Sección y perfil observable en `thefts`; tabla `packaging_finds` (blísteres y envoltorios encontrados) |

**Bases de datos anteriores a Flyway** (creadas con `ddl-auto=update`): en el primer arranque Flyway las marca como versión 1 (*baseline*) y aplica solo V2, V3 y V4. Por eso V1 no se ejecuta sobre ellas. Si V2 encuentra datos que no puede convertir (estados desconocidos, usuarios duplicados, turnos con fin anterior al inicio…), se detiene sin cambiar nada y el mensaje indica qué corregir.

**Para cambiar el esquema:** crea `V6__descripcion.sql` (y así sucesivamente) y cambia la entidad. **Nunca edites una migración ya aplicada**: Flyway detecta el cambio de checksum y no arranca.

## Tests

```bash
./mvnw test
```

Cada `push` o pull request a GitHub lanza el workflow `.github/workflows/ci.yml`, que ejecuta estos tests y compila el frontend.

Los tests usan un **PostgreSQL real embebido** (no necesitan Docker ni PostgreSQL instalado). Ejecutan las mismas migraciones que producción e incluyen pruebas de migración sobre una base de datos vacía y sobre una heredada de Hibernate con datos antiguos.

## Estructura del backend

```
src/main/java/com/manuel/vigicontrol
├── auth/          login, /auth/me (sin registro público)
├── security/      JWT, filtro, configuración de Spring Security
├── config/        CORS, OpenAPI, admin inicial
├── common/        ApiResponse, usuario actual
├── exception/     excepciones y handler global
├── user/  incident/  intervention/  shift/   (controller · dto · entity · enums · mapper · repository · service)
├── asset/ lostitem/ visit/ contractor/ complaint/ maintenance/ handover/ patrol/ theft/ fire/
│                  módulos de control: un paquete plano por módulo (Entity, Repository, Dtos, Service, Controller)
├── alert/         GET /alerts (resumen para el panel y el menú)
└── shared/enums/  StoreZone
```
