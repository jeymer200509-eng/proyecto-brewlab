# Fase 4 (Puerta 2) — Plan Técnico y Decisiones de Arquitectura (ADR)

## 1. Pila Tecnológica del Entregable Sprint 1 (`spring.io`)
- **Framework Base:** Spring Boot `4.1.2` (generado bajo estándar `spring.io`, empaquetado `JAR` ejecutable con Tomcat embebido).
- **Lenguaje:** Java `21`.
- **Capa Web:** Arquitectura monolítica modular con **Spring MVC** (`@Controller`, sin API REST) + **Thymeleaf** (`src/main/resources/templates/*.html`) + patrón `POST-Redirect-GET`.
- **Seguridad:** **Spring Security** sin estado de sesión (`SessionCreationPolicy.STATELESS`), filtro `JwtCookieAuthenticationFilter` (`OncePerRequestFilter`), JWT firmado con `HMAC-SHA256` (`jjwt 0.12.6`) almacenado en cookie `brewlab_jwt` (`HttpOnly; SameSite=Strict`), contraseñas con `BCryptPasswordEncoder` y protección CSRF por cookie (`CookieCsrfTokenRepository`).
- **Persistencia Relacional SQL:** Spring JDBC (`HikariDataSource`) + migraciones versionadas con verificación `SHA-256` (`SchemaMigrator`, `V001` a `V003`). Configurado para **PostgreSQL** (`jdbc:postgresql://localhost:5432/brewlab_sprint1`) con respaldo relacional automático en disco (`H2 MODE=PostgreSQL`) cuando no hay instancia PostgreSQL local activa.
- **Pruebas:** `@SpringBootTest` + `@AutoConfigureMockMvc` (`MockMvc`) + JUnit 5 sobre base relacional limpia en memoria.

---

## 2. Registros de Decisión de Arquitectura (ADR)

| ADR | Decisión | Justificación |
| :--- | :--- | :--- |
| **ADR-01** | **Spring Boot + Spring MVC + Thymeleaf en lugar de API REST** | Cumple estrictamente el Plan de Trabajo (Tecnología Propuesta) con páginas HTML renderizadas en el servidor, formularios `POST` y redirecciones MVC. |
| **ADR-02** | **Spring Security `STATELESS` con JWT en cookie `HttpOnly` + `token_version`** | Evita exposición del JWT en `localStorage` y permite revocación real inmediata al cerrar sesión (**HU-02**) o al desactivar una cuenta (**HU-03**). |
| **ADR-03** | **Autorización por roles en `SecurityFilterChain` + filtro `user_id` en repositorios** | Garantiza **HU-04** en servidor: `/app/admin/**` exige `ROLE_ADMIN` (HTTP `403 Forbidden` a `ROLE_USUARIO`) y cada repositorio filtra por `user_id`. |
| **ADR-04** | **Separación `CoffeeLot` (1) : `RoastBatch` (N) y cálculo dinámico de `RoastAge`** | Permite múltiples tuestes por lote de café verde y calcula los días transcurridos dinámicamente en cada consulta (**HU-08**). |
| **ADR-05** | **Preservación estricta de `NULL` (`JdbcUtils` + `Formats`)** | Impide que valores desconocidos se guarden o muestren como `0`; en Thymeleaf se renderizan como `—`. |
| **ADR-06** | **Aislamiento total del entregable Sprint 1 (`brewlab-sprint1/`)** | Mantiene intacto el proyecto anterior de la raíz mientras entrega un proyecto Spring Boot autónomo solo con `HU-01..HU-08`. |

---

## 3. Esquema de Base de Datos (Sprint 1: V001 – V003)
- **V001 (`V001__users_roles_and_auth.sql`):** `users` (`id`, `email`, `display_name`, `password_hash`, `role`, `active`, `is_demo`, `token_version`, `created_at`, `updated_at`, `last_login_at`).
- **V002 (`V002__coffee_library.sql`):** `coffee_lots`, `roast_batches` (clave foránea a `users.id` y `coffee_lots.id`).
- **V003 (`V003__equipment_and_water.sql`):** `equipment`, `water_profiles` (clave foránea a `users.id`).

---

## 4. Catálogo de Rutas Spring MVC del Sprint 1

| Ruta | Método | Acceso (Spring Security) | Controlador | Historia |
| :--- | :--- | :--- | :--- | :--- |
| `/` | `GET` | `permitAll` -> redirige a `/app/inicio` | `AuthController` | HU-01 |
| `/auth/login` | `GET`, `POST` | `permitAll` + CSRF | `AuthController` | HU-01 |
| `/auth/registro` | `GET`, `POST` | `permitAll` (crea solo `USUARIO`) + CSRF | `AuthController` | HU-01 / HU-04 |
| `/auth/salir` | `POST` | `permitAll` (revoca token si existe) + CSRF | `AuthController` | HU-02 |
| `/app/inicio` | `GET` | `.authenticated()` | `DashboardController` | HU-01 / HU-04 |
| `/app/cafes` | `GET`, `POST` | `.authenticated()` (aislado por `user_id`) | `CoffeeLibraryController` | HU-05, HU-06, HU-08 |
| `/app/cafes/lote` | `GET` | `.authenticated()` (aislado por `user_id`) | `CoffeeLibraryController` | HU-06, HU-08 |
| `/app/equipos` | `GET`, `POST` | `.authenticated()` (aislado por `user_id`) | `EquipmentWaterController` | HU-07 |
| `/app/admin/usuarios` | `GET`, `POST` | `.hasRole("ADMIN")` (HTTP `403` a `USUARIO`) | `AdminUsersController` | HU-03, HU-04 |
