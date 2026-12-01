# Fase 4 (Puerta 2) — Plan Técnico, ADRs y Catálogo de Rutas (v1.0.0 Final)

## 1. Decisiones de Arquitectura (ADR-01 a ADR-09)
- **ADR-01:** Spring Boot 4.1.2 + Spring MVC + Thymeleaf renderizado en servidor (sin API REST).
- **ADR-02:** Spring Security `STATELESS` con JWT `HS256` en cookie `HttpOnly` + revocación inmediata por `token_version` + CSRF por cookie.
- **ADR-03:** Autorización por roles (`ROLE_ADMIN` en `/app/admin/**`, HTTP `403` a `ROLE_USUARIO`) y aislamiento estricto por `user_id` en todos los repositorios.
- **ADR-04:** Separación `CoffeeLot` (1) : `RoastBatch` (N) y cálculo dinámico de días desde tostión (`RoastAge`).
- **ADR-05:** Preservación estricta de `NULL` (`—`) en SQL, vistas y gráficos (`null` jamás se dibuja como `0`).
- **ADR-06:** Instantánea inmutable de receta + cronómetro reconstruido desde marcas temporales (`BrewTimerEngine`) + idempotencia de eventos.
- **ADR-07:** Base de datos PostgreSQL 15 creada y administrada por aparte (15 tablas externas, cero `.sql`/`.db` en el repositorio).
- **ADR-08:** Taxonomía sensorial original versionada (`brewlab-v1.0`, rueda SVG concéntrica + lista accesible por teclado) sin reproducir ni modificar la rueda SCA/WCR, con bloque afectivo separado (`preference_records`).
- **ADR-09:** Portada pública Landing Page (`GET /`) coherente con el sistema visual *Scientific Immersion* sin dependencias CDN externas.

---

## 2. Catálogo Completo de Rutas Spring MVC (v1.0.0)

| Ruta | Método | Acceso | Controlador | Alcance |
| :--- | :--- | :--- | :--- | :--- |
| `/` | `GET` | `permitAll` | `LandingController` | Portada pública |
| `/auth/login`, `/auth/registro`, `/auth/salir` | `GET`/`POST` | `permitAll` + CSRF | `AuthController` | HU-01, HU-02 |
| `/app/inicio` | `GET` | `.authenticated()` | `DashboardController` | Panel general |
| `/app/cafes`, `/app/cafes/lote` | `GET`/`POST` | `.authenticated()` | `CoffeeLibraryController` | HU-05, HU-06, HU-08 |
| `/app/equipos` | `GET`/`POST` | `.authenticated()` | `EquipmentWaterController` | HU-07 |
| `/app/recetas`, `/app/recetas/detalle` | `GET`/`POST` | `.authenticated()` | `RecipeController` | HU-09, HU-10, HU-11 |
| `/app/preparacion` | `GET`/`POST` | `.authenticated()` | `BrewAssistantController` | HU-12, HU-13 |
| `/app/historial` | `GET` | `.authenticated()` | `BrewAssistantController` | HU-14 |
| `/app/catacion` | `GET`/`POST` | `.authenticated()` | `SensoryLabController` | HU-15, HU-16, HU-17 |
| `/app/analisis` | `GET` | `.authenticated()` | `AnalyticsController` | HU-17, HU-18 |
| `/app/ficha` | `GET` | `.authenticated()` | `ConsolidatedDossierController` | HU-19 |
| `/app/admin/usuarios` | `GET`/`POST` | `.hasRole("ADMIN")` (`403`) | `AdminUsersController` | HU-03, HU-04 |
| `/app/admin/estado` | `GET` | `.hasRole("ADMIN")` (`403`) | `AdminSystemStatusController` | HU-20 |
