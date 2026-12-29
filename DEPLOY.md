# Despliegue con Docker

## Flujo de trabajo Git

- `main` siempre debe quedar desplegable: solo se integra vía Pull Request.
- Ramas de trabajo cortas desde `main`: `feat/<tema>`, `fix/<tema>`, `docs/<tema>`, `chore/<tema>`.
- PR a `main` con al menos 1 revisión; el CI (`.github/workflows/ci.yml`) debe pasar:
  backend (`./mvnw test`), frontend (`npm run build` + `npm test`) y build de imágenes Docker.
- Commits cortos y descriptivos (preferentemente Conventional Commits: `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:`).
- No commitear secretos: usar `.env` (ignorado por git) a partir de `.env.example`.

## Requisitos

- Docker Engine 24+ con Docker Compose v2 (`docker compose version`).

## Configuración

1. Crear `.env` en la raíz (copiar `.env.example`).
2. Generar `JWT_SECRET` (obligatorio, base64 de al menos 32 bytes):

   ```bash
   openssl rand -base64 32
   ```

   PowerShell:

   ```powershell
   [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
   ```

3. Ajustar `DB_PASSWORD`, `APP_USER`, `APP_PASSWORD` y `FE_PORT` si hace falta.

## Levantar el stack

```bash
docker compose up -d --build
```

Servicios:

| Servicio | Imagen | Descripción |
|----------|--------|-------------|
| `frontend` | `nginx` + build Angular | Único punto de entrada (puerto `FE_PORT`, por defecto 80). Nginx sirve la SPA y hace proxy de `/api`, `/game-ws`, `/swagger-ui`, `/v3/api-docs` al backend. |
| `backend` | Spring Boot (Java 21) | API REST + WebSocket STOMP en `:8080` (solo red interna de Compose). |
| `postgres` | `postgres:16-alpine` | Base de datos con volumen `pgdata`. |

URLs:

- App: `http://localhost`
- Swagger UI: `http://localhost/swagger-ui.html`

## Operación

```bash
docker compose ps
docker compose logs -f backend
docker compose up -d --build frontend   # reconstruir un servicio tras cambios
docker compose down                      # detener (conserva datos)
docker compose down -v                   # detener y borrar la base de datos
```

Configuración del backend vía variables de entorno de `docker-compose.yml`
(Spring Boot las mapea automáticamente):

| Variable | Uso |
|----------|-----|
| `JWT_SECRET` | Secreto JWT (base64 ≥ 32 bytes). Obligatorio. |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos separados por coma (patrones); por defecto `*`. |
| `DB_PASSWORD` | Password de PostgreSQL. |
| `SPRING_DATASOURCE_URL` / `..._USERNAME` / `..._PASSWORD` | Conexión a la base. |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `update` en Compose (H2 en dev usa `create-drop`). |
| `SPRING_SECURITY_USER_NAME` / `SPRING_SECURITY_USER_PASSWORD` | Credenciales HTTP Basic. |

## Notas

- El build del backend usa `mvn package -DskipTests`; los tests corren en CI.
- El frontend usa rutas relativas (`/api`, `/game-ws`), por eso todo pasa por el nginx del contenedor `frontend`.
- Para desarrollo local sin Docker: `BE/` con `./mvnw.cmd spring-boot:run` y `FE/` con `npm start` (proxy a `localhost:8080`).
