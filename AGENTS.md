# Pokémon TCG Clone — Agent Guide

Two-module monorepo (`BE/` + `FE/`). Academic project (Programación 3, UTN-FRC).

## Repo map

| Path | Stack | Key files |
|------|-------|-----------|
| `BE/` | Java 21, Spring Boot 3.4.3, Maven | `pom.xml`, `src/main/java/.../Application.java` |
| `FE/` | Angular 22.0, TypeScript ~6.0 | `package.json`, `angular.json` |

## Build & dev commands

| Layer | Command | Notes |
|-------|---------|-------|
| BE | `cd BE && ./mvnw.cmd clean install` | Maven wrapper (`.cmd` on Windows) |
| BE test | `cd BE && ./mvnw.cmd test` | JUnit 5 + Mockito |
| BE verify + coverage | `cd BE && ./mvnw.cmd verify` | Tests + JaCoCo coverage check |
| BE checkstyle | `cd BE && ./mvnw.cmd checkstyle:check` | Config at `.code_quality/checkstyle_rules.xml` |
| BE pmd | `cd BE && ./mvnw.cmd pmd:check` | Config at `.code_quality/pmd_rules.xml` |
| FE dev | `cd FE && npm start` | Serves on `http://localhost:4200` |
| FE build | `cd FE && npm run build` | Outputs to `dist/` |
| FE test | `cd FE && npm test` | Vitest (via `@analogjs/vitest-angular`) |

## Architecture

- **BE entrypoint**: `ar.edu.utn.frc.tup.piii.Application` (`BE/src/main/java/.../Application.java:9`)
- **FE entrypoint**: `src/main.ts`, bootstrap via `app.config.ts` + `app.routes.ts`
- **Database**: H2 in-memory for dev (`jdbc:h2:mem:test`), `ddl-auto=create-drop`. PostgreSQL for production.
- **API docs**: Swagger UI at `BE/swagger-ui.html` (SpringDoc OpenAPI)
- **Real-time**: WebSocket STOMP (`GameWebSocketController`, `GameBroadcastManager`, `GameSessionManager`, `FogOfWarFilter`, `TurnTimeoutTask`)
- **Auth**: JWT via Spring Security OAuth2 Resource Server
- **Card catalog**: External API `pokemontcg.io`, cached via Caffeine Cache (`CardCacheManager`)
- **Services return DTOs** (not JPA entities) at the API boundary; `AttackService`, `TurnService` map internally via `GenericMapper`
- **All card lookups** go through `CardService.getCardById()` (cache → DB fallback); `CardCacheManager` is an internal detail of `CardService`
- **Constructor injection** is used project-wide (no `@Autowired` field injection)

## Per-module instruction files

- **`BE/agents/AGENTS.md`** — class model, entity relationships, enums (SDD architectural contract)
- **`FE/AGENTS.md`** — Angular/TS conventions (signals, OnPush, input/output, inject, native control flow) + UI/design guidelines (theme colors, fonts, animations, accessibility)
- **`BE/SDD.md`** — backend spec-driven development (all game rules as specs)
- **`BE/agents/GAME_SPEC.md`** — detailed game rules, FSM, combat pipeline, fog-of-war
- **`BE/agents/rules/testing-architecture.md`** — JUnit 5 testing style: no `@SpringBootTest` in unit tests, use `@Mock` + `@InjectMocks`, JaCoCo target 80%
- **`BE/agents/decisions.md`** — architecture decision records (ID types, JPA, cache, auth, game state)

## Key conventions

- BE uses **Lombok**, **ModelMapper** for DTO mapping
- BE unit tests: **no `@SpringBootTest`** — use `@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks`
- BE integration: `@DataJpaTest` for repos, `@WebMvcTest` for controllers
- BE coverage: JaCoCo check enforced via `mvn verify` (thresholds: LINE ≥ 0.18, BRANCH ≥ 0.09; target: 0.80)
- FE: Angular 22 **standalone components** (no NgModules; do NOT set `standalone: true` — it's default)
- FE: signals for state, `computed()` for derived state, `resource()`/`httpResource()` for async data, `OnPush` change detection
- FE: native `@if`/`@for`/`@switch` over structural directives
- FE: `input()`/`output()` functions (not decorators)
