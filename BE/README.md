# Backend - Pokémon TCG

## 🚀 Desarrollo Local (Pull & Run)

### Prerrequisitos (una vez por máquina)
- **Java 21** (JDK) + `JAVA_HOME` configurado
- **Maven** (incluido wrapper `./mvnw.cmd`)

### Setup inicial (una vez por dev)
```bash
# 1. Clonar repo
git clone <repo-url>
cd tpi-pokemon-2w2-10/BE

# 2. Crear config local con secret único
cp src/main/resources/application-local.properties.template src/main/resources/application-local.properties
# Editar jwt.secret con valor generado:
#   Linux/Mac: openssl rand -base64 32
#   Windows PowerShell: [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
```

### Ejecutar

| IDE / Terminal | Cómo |
|----------------|------|
| **IntelliJ** | ▶ **Spring Boot (local)** (config compartida en `.idea/runConfigurations/`) |
| **VS Code** | `F5` → **Spring Boot (local)** (config local) |
| **Terminal** | `SPRING_PROFILES_ACTIVE=local ./mvnw.cmd spring-boot:run` |

La app levanta en `http://localhost:8080` · Swagger UI: `http://localhost:8080/swagger-ui.html`

---

### Tests
```bash
cd BE
./mvnw.cmd test           # Unit + integration
./mvnw.cmd verify         # Tests + JaCoCo coverage check
./mvnw.cmd checkstyle:check  # Checkstyle
./mvnw.cmd pmd:check        # PMD
```

---

## 📁 Estructura Principal
```
BE/
├── src/main/java/ar/edu/utn/frc/tup/piii/
│   ├── Application.java                 # Entry point
│   ├── configs/                         # Spring configs (WebSocket, Security, etc.)
│   ├── controllers/                     # REST controllers
│   ├── services/                        # Business logic (game, card, auth, deck)
│   ├── repositories/                    # JPA repositories
│   ├── domains/                         # Entities & enums
│   ├── dtos/                            # Data Transfer Objects
│   ├── utils/                           # Helpers (JWT, mappers)
│   └── websockets/                      # STOMP WebSocket handling
├── src/main/resources/
│   ├── application.properties           # Config base (prod-ready, no secrets)
│   └── application-local.properties.template  # Template para dev local
├── src/test/                            # Unit & integration tests
├── pom.xml                              # Maven config
└── mvnw.cmd                             # Maven wrapper
```

---

## 🔐 Secrets Management
| Archivo | Propósito | Git |
|---------|-----------|-----|
| `application.properties` | Config base, **sin secrets**|
| `application-local.properties.template` | Template para dev |
| `application-local.properties` | **Secret único por dev** | ❌ `.gitignore` |
| `JWT_SECRET` env var | Producción | ❌ Solo en servidor/CI |

---

## 🧪 Tech Stack
- Java 21
- Spring Boot 3.4.3
- Spring Security + JWT (OAuth2 Resource Server)
- Spring Data JPA (H2 dev / PostgreSQL prod)
- WebSocket STOMP (SockJS fallback)
- Caffeine Cache (card catalog)
- JUnit 5 + Mockito + JaCoCo
- Checkstyle + PMD