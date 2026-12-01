# VisionSync Backend

API REST para gestión de exámenes oftalmológicos (MVP académico). Desarrollada con Spring Boot 3.2.5, Java 17, H2 (persistente en archivo), JPA/Hibernate y seguridad JWT.

---

## Entidades y Diagrama (texto)

```
┌─────────────┐       ┌─────────────┐       ┌─────────────┐
│   Usuario   │       │  Paciente   │       │  Examen     │
├─────────────┤       ├─────────────┤       ├─────────────┤
│ id (PK)     │       │ id (PK)     │       │ id (PK)     │
│ email (UQ)  │       │ rut (UQ)    │       │ tipo        │
│ passwordHash│       │ nombre      │       │ ojo         │
│ nombre      │       │ fechaNac    │       │ profesional │
│ rol         │◄──────│ creadoEn    │       │ sucursal    │
│ pacienteId  │  1:N  └─────────────┘       │ fechaHora   │
│ resetCode   │              ▲              │ estado      │
│ resetExpiry │              │              │ observac.   │
└─────────────┘              │              │ documentoId │
                             │              │ datosInforme│
              ┌─────────────┴─────────────┐  │ resultadoRes│
              │      TipoInforme          │  │ actualizadoPor│
              ├───────────────────────────┤  │ actualizadoEn │
              │ id (PK)                   │  │ creadoEn      │
              │ nombre (UQ)               │  └──────┬────────┘
              │ descripcion               │         │
              └─────────────┬─────────────┘         │
                            │                       │
              ┌─────────────┴─────────────┐         │
              │       Documento           │         │
              ├───────────────────────────┤         │
              │ id (PK)                   │         │
              │ examen_id (FK)            │─────────┘
              │ nombreArchivo             │
              │ tipoMime                  │
              │ ruta                      │
              │ descripcionAccesible      │
              │ subidoEn                  │
              └───────────────────────────┘
```

**Relaciones clave:**
- `Usuario` 1:N `Paciente` (campo `pacienteId` en Usuario, solo para rol PACIENTE)
- `Paciente` 1:N `Examen`
- `TipoInforme` 1:N `Examen` (opcional, ManyToOne)
- `Examen` 1:1 `Documento` (opcional, `documentoId`)

---

## Endpoints y Roles

| Método | Ruta | Roles permitidos | Descripción |
|--------|------|------------------|-------------|
| **Auth** |
| POST | `/api/auth/login` | Público | Login, devuelve JWT |
| POST | `/api/auth/registro` | Público | Registro paciente (rol PACIENTE) |
| POST | `/api/auth/recuperar` | Público | Genera código 6 dígitos (15 min) |
| POST | `/api/auth/restablecer` | Público | Valida código y cambia password |
| **Usuarios** |
| GET | `/api/usuarios/me` | Autenticado | Perfil propio |
| PUT | `/api/usuarios/me` | Autenticado | Actualiza nombre/email propio |
| PUT | `/api/usuarios/me/password` | Autenticado | Cambia password propia (valida actual) |
| GET | `/api/usuarios` | ADMINISTRADOR | Lista todos (sin passwords) |
| POST | `/api/usuarios` | ADMINISTRADOR | Crea usuario (nombre, email, password, rol) |
| PUT | `/api/usuarios/{id}` | ADMINISTRADOR | Actualiza usuario (incluye cambio de rol) |
| DELETE | `/api/usuarios/{id}` | ADMINISTRADOR | Elimina usuario |
| **Tipos de Informe** |
| GET | `/api/tipos-informe` | Autenticado (todos) | Lista 6 tipos semilla |
| POST | `/api/tipos-informe` | ADMINISTRADOR | Crea tipo |
| PUT | `/api/tipos-informe/{id}` | ADMINISTRADOR | Actualiza tipo |
| DELETE | `/api/tipos-informe/{id}` | ADMINISTRADOR | Elimina tipo |
| **Pacientes** |
| GET | `/api/pacientes` | TECNOLOGO, MEDICO | Lista pacientes |
| GET | `/api/pacientes/{id}` | TECNOLOGO, MEDICO, PACIENTE* | Detalle paciente |
| GET | `/api/pacientes/{id}/historial` | ADMIN, TECNOLOGO, MEDICO, PACIENTE* | Exámenes ordenados por fecha ↓ |
| POST | `/api/pacientes` | TECNOLOGO | Crea paciente |
| PUT | `/api/pacientes/{id}` | TECNOLOGO | Actualiza paciente |
| DELETE | `/api/pacientes/{id}` | TECNOLOGO | Elimina paciente |
| **Exámenes** |
| GET | `/api/examenes` | TECNOLOGO, MEDICO, PACIENTE* | Lista con filtros (texto, tipo, estado, actualizadoDesde) |
| GET | `/api/examenes/{id}` | TECNOLOGO, MEDICO, PACIENTE* | Detalle examen |
| POST | `/api/examenes` | TECNOLOGO | Crea examen (estado PENDIENTE) |
| PUT | `/api/examenes/{id}` | TECNOLOGO (todo), MEDICO (estado, obs, datos, resumen) | Actualiza |
| DELETE | `/api/examenes/{id}` | TECNOLOGO | Elimina |
| POST | `/api/examenes/{id}/documento` | TECNOLOGO | Sube PDF/imagen |
| GET | `/api/examenes/documentos/{id}/archivo` | TECNOLOGO, MEDICO, PACIENTE* | Descarga documento |

\* **PACIENTE** solo accede a sus propios recursos (validación en servicio → 403 si no corresponde).

---

## Cómo ejecutar

### Requisitos
- Java 17 (JDK)
- Maven (incluido wrapper `mvnw`)

### Variables de entorno
| Variable | Descripción | Requerida |
|----------|-------------|-----------|
| `JWT_SECRET` | Clave Base64 para firmar tokens (mín. 32 bytes) | No (hay default en `application.properties`) |

### Local
```bash
# Windows
.\mvnw spring-boot:run

# Linux/macOS
./mvnw spring-boot:run
```

- API base: `http://localhost:8080/api`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/visionsync`)

---

## Usuarios de prueba (se crean al iniciar si la BD está vacía)

Todos con contraseña: **`demo1234`**

| Email | Rol | Paciente vinculado |
|-------|-----|-------------------|
| `admin@visionsync.test` | ADMINISTRADOR | — |
| `tecnologo@visionsync.test` | TECNOLOGO | — |
| `medico@visionsync.test` | MEDICO | — |
| `paciente@visionsync.test` | PACIENTE | Paciente Ficticio Uno (3+ exámenes AUTORIZADOS) |

---

## Acceso desde el teléfono (misma red LAN)

1. **Misma red**: Conecta el móvil a la misma Wi-Fi que el PC.
2. **IP del PC**: En Windows, `ipconfig` → busca `IPv4` (ej. `192.168.1.42`).
3. **Firewall Windows**: Abre el puerto 8080 (entrada TCP):
   ```powershell
   New-NetFirewallRule -DisplayName "VisionSync 8080" -Direction Inbound -LocalPort 8080 -Protocol TCP -Action Allow
   ```
4. **URL en el móvil**: `http://<IP-LAN>:8080/api/` (ej. `http://192.168.1.42:8080/api/`)
5. **Swagger en el móvil**: `http://<IP-LAN>:8080/swagger-ui.html`
6. **JWT_SECRET**: Define la misma variable en el entorno donde arranca el backend (el script `levantar-backend.sh/.bat` lo hace automáticamente si no existe).

> ⚠️ No uses `localhost` ni `127.0.0.1` desde el móvil; usa la IP LAN del PC.

---

## Scripts de arranque

| Script | SO | Qué hace |
|--------|----|----------|
| `levantar-backend.bat` | Windows | Verifica Java 17, define `JWT_SECRET` si falta, ejecuta `mvnw spring-boot:run` |
| `levantar-backend.sh` | Linux/macOS | Igual que el `.bat` pero en bash |

Ejemplo uso:
```cmd
# Windows
backend\levantar-backend.bat
```
```bash
# Linux/macOS
./backend/levantar-backend.sh
```

---

## Estructura del proyecto

```
backend/
├── src/main/java/com/duoc/visionsync/
│   ├── config/           # OpenAPI, Security
│   ├── controller/       # REST controllers
│   ├── model/
│   │   ├── dto/          # Request/Response DTOs
│   │   ├── entity/       # JPA entities
│   │   └── enums/        # EstadoExamen, Ojo, Rol
│   ├── repository/       # Spring Data JPA
│   ├── security/         # JWT filter, util, config
│   ├── service/          # Business logic
│   ├── util/             # DataInitializer (seeds)
│   └── VisionSyncBackendApplication.java
├── src/main/resources/
│   └── application.properties
├── src/test/             # ExamenServiceTest (Mockito)
├── levantar-backend.bat
├── levantar-backend.sh
├── mvnw / mvnw.cmd
├── pom.xml
└── README.md
```

---

## Tests

```bash
.\mvnw test
```

Incluye `ExamenServiceTest` que verifica:
- PACIENTE recibe `AccessDeniedException` al pedir examen ajeno
- PACIENTE obtiene su examen correctamente
- Filtrado por `pacienteId` en request attribute

---

## Notas

- Base de datos H2 persistente en `backend/data/visionsync.mv.db`
- Archivos subidos en `backend/uploads/`
- Contraseñas hasheadas con BCrypt
- Tokens JWT expiran a 24h (configurable en `app.jwt.expiration`)
- CORS abierto (`*`) para desarrollo