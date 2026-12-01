# Fase 4 (Puerta 2) — Plan Técnico y Decisiones de Arquitectura (ADR · Sprint 2)

## 1. Pila Tecnológica del Entregable Sprint 2 (`spring.io`)
- **Framework Base:** Spring Boot `4.1.2` / Java `21` con Tomcat embebido (`BrewLabSprint2Application`).
- **Capa Web:** Arquitectura monolítica modular con **Spring MVC** (`@Controller`, sin API REST) + **Thymeleaf** (`src/main/resources/templates/`) + patrón `POST-Redirect-GET`.
- **Seguridad:** **Spring Security** sin estado (`SessionCreationPolicy.STATELESS`), filtro `JwtCookieAuthenticationFilter`, JWT `HS256` (`jjwt 0.12.6`) en cookie `brewlab_jwt` (`HttpOnly; SameSite=Strict`), `BCryptPasswordEncoder` y protección CSRF por cookie (`CookieCsrfTokenRepository`).
- **Persistencia Relacional SQL Externa:** Spring JDBC (`HikariDataSource`) conectado directamente a **PostgreSQL 15** externo (`jdbc:postgresql://localhost:5432/brewlab_sprint2`). La base de datos y sus 11 tablas se crean por aparte en pgAdmin 4 / `psql`; el proyecto no contiene archivos `.db` ni scripts `.sql`.
- **Pruebas:** JUnit 5 + `@SpringBootTest` + `@AutoConfigureMockMvc` (`MockMvc`) sobre base limpia en memoria (`scope=test`, `MODE=PostgreSQL`), sin crear archivos en disco ni modificar el PostgreSQL real.

---

## 2. Registros de Decisión de Arquitectura (ADR)

| ADR | Decisión | Justificación |
| :--- | :--- | :--- |
| **ADR-01** | **Spring Boot + Spring MVC + Thymeleaf (sin API REST)** | Cumple el Plan de Trabajo con vistas renderizadas en servidor, formularios `POST` y redirecciones MVC. |
| **ADR-02** | **Spring Security `STATELESS` con JWT en cookie `HttpOnly` + `token_version`** | Evita exposición del JWT en `localStorage` y permite revocación real inmediata (**HU-02**, **HU-03**). |
| **ADR-03** | **Autorización por roles (`ROLE_ADMIN`) + aislamiento `user_id` en todos los repositorios** | Garantiza **HU-04** y **HU-14** en servidor en cafés, equipos, recetas y sesiones de preparación. |
| **ADR-04** | **Separación `CoffeeLot` (1) : `RoastBatch` (N) y cálculo dinámico de `RoastAge`** | Permite múltiples tuestes por lote y calcula días transcurridos dinámicamente (**HU-08**). |
| **ADR-05** | **Preservación estricta de `NULL` (`JdbcUtils` + `Formats`)** | Impide que datos no medidos se guarden o muestren como `0`; en Thymeleaf aparecen como `—`. |
| **ADR-06** | **Instantánea inmutable de receta + cronómetro por marcas temporales (`BrewTimerEngine`)** | Editar una receta nunca reescribe sesiones pasadas (**HU-13**); recargar o cambiar de pestaña reconstruye el tiempo exacto sin inventar segundos (**HU-12**). |
| **ADR-07** | **Base de datos PostgreSQL 15 creada y administrada externamente (cero `.sql`/`.db` en el proyecto)** | Atiende la observación docente: desacopla la administración de la BD del código fuente y elimina cualquier archivo H2 embebido en el proyecto. |

---

## 3. Esquema Relacional Externo (PostgreSQL 15 — 11 Tablas)
1. `users` (HU-01..HU-04)
2. `coffee_lots`, `roast_batches` (HU-05, HU-06, HU-08)
3. `equipment`, `water_profiles` (HU-07)
4. `recipes`, `recipe_equipment`, `recipe_steps` (HU-09, HU-10, HU-11)
5. `brew_sessions`, `brew_session_equipment`, `brew_events` (HU-12, HU-13, HU-14)

---

## 4. Catálogo de Rutas Spring MVC (Sprint 1 + Sprint 2)

| Ruta | Método | Acceso (Spring Security) | Controlador | Historia |
| :--- | :--- | :--- | :--- | :--- |
| `/` | `GET` | `permitAll` -> redirige a `/app/inicio` | `AuthController` | HU-01 |
| `/auth/login` | `GET`, `POST` | `permitAll` + CSRF | `AuthController` | HU-01 |
| `/auth/registro` | `GET`, `POST` | `permitAll` (crea solo `USUARIO`) + CSRF | `AuthController` | HU-01, HU-04 |
| `/auth/salir` | `POST` | `permitAll` (revoca `token_version`) + CSRF | `AuthController` | HU-02 |
| `/app/inicio` | `GET` | `.authenticated()` | `DashboardController` | HU-01..HU-14 |
| `/app/cafes` | `GET`, `POST` | `.authenticated()` (`user_id`) | `CoffeeLibraryController` | HU-05, HU-06, HU-08 |
| `/app/cafes/lote` | `GET` | `.authenticated()` (`user_id`) | `CoffeeLibraryController` | HU-06, HU-08 |
| `/app/equipos` | `GET`, `POST` | `.authenticated()` (`user_id`) | `EquipmentWaterController` | HU-07 |
| `/app/recetas` | `GET`, `POST` | `.authenticated()` (`user_id`) | `RecipeController` | HU-09, HU-10, HU-11 |
| `/app/recetas/detalle` | `GET` | `.authenticated()` (`user_id`) | `RecipeController` | HU-10, HU-11 |
| `/app/preparacion` | `GET`, `POST` | `.authenticated()` (`user_id`) | `BrewAssistantController` | HU-12, HU-13 |
| `/app/historial` | `GET` | `.authenticated()` (`user_id`) | `BrewAssistantController` | HU-14 |
| `/app/admin/usuarios` | `GET`, `POST` | `.hasRole("ADMIN")` (`403` a `USUARIO`) | `AdminUsersController` | HU-03, HU-04 |
