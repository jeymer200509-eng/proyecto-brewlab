# Fases 6 y 7 — Matriz de Trazabilidad, Evidencias y Actas del Sprint 2

## 1. Matriz de Trazabilidad Acumulada (HU-01 a HU-14)

| HU | Requisito / Regla | Implementación (`brewlab-sprint2`) | Prueba Automatizada | Estado |
| :--- | :--- | :--- | :--- | :--- |
| **HU-01** | Login con JWT `HS256` en cookie `HttpOnly; SameSite=Strict` + CSRF. | `AuthController`, `JwtService`, `SecurityConfig` | `hu01_hu02_login_csrf_and_logout_revocation` | Verificado |
| **HU-02** | Logout con incremento de `token_version` y expiración de cookie. | `AuthController.handleLogout`, `UserRepository` | `hu01_hu02_login_csrf_and_logout_revocation` | Verificado |
| **HU-03** | Gestión de cuentas de prueba y perfiles por `ADMIN`. | `AdminUsersController`, `templates/admin/users.html` | `hu03_hu04_admin_roles_and_server_authorization` | Verificado |
| **HU-04** | Verificación en servidor de roles (`403` en `/app/admin/**`) y aislamiento `user_id`. | `SecurityConfig`, repositorios JDBC | `hu03_hu04_admin_roles_and_server_authorization` | Verificado |
| **HU-05** | Registro de `CoffeeLot` con trazabilidad y preservación de `NULL` (`—`). | `CoffeeLibraryController`, `CoffeeLotRepository` | `hu05_hu06_hu07_hu08_coffee_roast_age_equipment_and_water` | Verificado |
| **HU-06** | Edición, búsqueda, listado y archivado de cafés propios. | `CoffeeLibraryController`, `templates/coffee/*` | `hu05_hu06_hu07_hu08_coffee_roast_age_equipment_and_water` | Verificado |
| **HU-07** | Gestión de equipos (molinos, métodos/drippers, etc.) y perfiles de agua. | `EquipmentWaterController`, `templates/equipment/index.html` | `hu05_hu06_hu07_hu08_coffee_roast_age_equipment_and_water` | Verificado |
| **HU-08** | Cálculo dinámico de días desde tostión (`RoastAge`) + aviso fecha futura. | `RoastAge`, `CoffeeLibraryController` | `roastAgeHandlesTodayPastAndFutureDates` + aceptación | Verificado |
| **HU-09** | Catálogo de métodos disponibles con parámetros base editables y ratio. | `BrewMethodCatalog`, `RecipeController`, `templates/recipes/list.html` | `hu09_hu10_hu11_methods_recipes_ratio_steps_coherence_and_isolation` | Verificado |
| **HU-10** | Creación, edición y duplicación de recetas vinculadas a café/método con ratio determinista `1:x`. | `Recipe`, `BrewRatio`, `RecipeRepository`, `RecipeController` | `brewRatioCalculatesDeterministicallyAndBlocksInvalidDose` + aceptación | Verificado |
| **HU-11** | Pasos de vertido ordenados (crear, editar, duplicar, reordenar, eliminar) y avisos no bloqueantes. | `RecipeStep`, `RecipeValidators`, `templates/recipes/detail.html` | `recipeCoherenceDetectsDecreasingCumulativeWaterAndSumMismatch` + aceptación | Verificado |
| **HU-12** | Preparación guiada con cronómetro JS basado en marcas temporales, pausa/reanudación, paso activo y recuperación al recargar. | `BrewTimerEngine`, `BrewAssistantController`, `templates/brew/index.html` | `timerEngineExcludesPausedDurationAndRecoversAcrossReload` + aceptación | Verificado |
| **HU-13** | Registro de tiempo real, parámetros medidos separados de la instantánea prevista, observaciones y correcciones auditables. | `BrewSession`, `BrewEvent`, `BrewSessionRepository` | `hu12_hu13_hu14_guided_brew_timer_pause_resume_actuals_and_history_filters` | Verificado |
| **HU-14** | Historial cronológico filtrable por café, método, estado y búsqueda textual, aislado por usuario. | `BrewAssistantController.sessionHistory`, `templates/brew/history.html` | `hu12_hu13_hu14_guided_brew_timer_pause_resume_actuals_and_history_filters` | Verificado |

---

## 2. Acta Breve de Sprint 2 Review
- **Fecha:** 27 de noviembre de 2026 (corte Sprint 2)
- **Incremento revisado:** Proyecto Spring Boot (`spring.io`) `brewlab-sprint2` conectado a **PostgreSQL 15 externo** (sin archivos `.db` ni scripts `.sql` dentro del proyecto), conservando el 100 % del Sprint 1 (`HU-01..HU-08`) y entregando el ciclo completo de Recetas, Métodos, Secuencias de Vertido, Preparación Guiada con Cronómetro determinista e Historial filtrable (`HU-09..HU-14`).
- **Resultado técnico:** Compilación, pruebas unitarias y de aceptación (`@SpringBootTest` + `MockMvc`) y empaquetado JAR aprobados mediante `.\mvnw.cmd test package`.

---

## 3. Acta Breve de Sprint 2 Retrospective
- **Qué salió bien:**
  - Separar completamente la base de datos hacia PostgreSQL 15 externo dejó el repositorio en VS Code limpio, profesional y 100 % alineado con la observación docente.
  - Persistir `startedAt`, `pausedAt`, `accumulatedPauseMs` e instantáneas JSON de pasos garantizó un cronómetro confiable ante pausas y recargas sin perder trazabilidad.
- **Qué mejorar para Sprint 3:**
  - Conectar directamente cada `BrewSession` completada con el módulo de **Catación / Sensory Lab** (`HU-15`, `HU-16`), gráficos de perfil sensorial (`HU-17`), comparador lado a lado (`HU-18`), ficha consolidada (`HU-19`) y panel de verificación del Administrador (`HU-20`).
