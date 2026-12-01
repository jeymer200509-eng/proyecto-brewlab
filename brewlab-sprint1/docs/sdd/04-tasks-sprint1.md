# Fase 5 (Puerta 3) — Desglose de Tareas y Tablero Kanban del Sprint 1

**Sprint 1:** 16 al 20 de noviembre de 2026  
**Puntos de Historia:** 13  
**Carga Estimada:** 22 horas (Jeymer Gómez Vera)  

---

## 1. Lista de Tareas (tasks.md)

| ID | Tarea | Historia(s) | Horas Est. | Estado |
| :--- | :--- | :--- | :--- | :--- |
| **T1-01** | Redactar Constitución (Fase 0), Contexto (Fases 1-2), Especificación v1.0 (Fase 3) y Plan Técnico/ADRs (Fase 4). | SDD 0–4 | 4 h | Hecho |
| **T1-02** | Configurar proyecto Maven independiente (`pom.xml`, `web.xml`, filtros `PublicAccessFilter` y `JwtAuthFilter`, `DataSourceFactory` y migraciones `V001..V003`). | Base + HU-04 | 3 h | Hecho |
| **T1-03** | Implementar hash PBKDF2 (`PasswordHasher`), emisión/verificación JWT `HS256` con rol (`JwtService`), protección CSRF (`CsrfTokens`) y `AuthServlet` (`/auth/login`, `/auth/registro`, `/auth/salir`). | HU-01, HU-02 | 4 h | Hecho |
| **T1-04** | Implementar perfiles `USUARIO` y `ADMIN` (`Role`, `User`, `UserRepository`, `AdminUsersServlet`, `/app/admin/usuarios`) y verificación de acceso `403` + aislamiento por `user_id`. | HU-03, HU-04 | 3 h | Hecho |
| **T1-05** | Implementar Biblioteca de Cafés (`CoffeeLot`, `RoastBatch`, `CoffeeValidators`, repositorios, `CoffeeLibraryServlet` y vistas `list.jsp` / `detail.jsp`). | HU-05, HU-06 | 4 h | Hecho |
| **T1-06** | Implementar cálculo dinámico de edad de tostión (`RoastAge`) con advertencia de fecha futura y visualización en listado/detalle. | HU-08 | 1 h | Hecho |
| **T1-07** | Implementar gestión de molinos, métodos/equipos y perfiles de agua (`Equipment`, `WaterProfile`, `EquipmentValidators`, `EquipmentWaterServlet`, `equipment/index.jsp`). | HU-07 | 2 h | Hecho |
| **T1-08** | Implementar pruebas automatizadas JUnit 5 (`Sprint1AcceptanceTest`), siembra `[DEMO]` y matriz de trazabilidad con actas de Review/Retrospective. | HU-01..HU-08 | 1 h | Hecho |
| **Total** | | **13 puntos** | **22 h** | **Completado** |

---

## 2. Tablero Kanban del Sprint 1 (Cierre)

| Por hacer | En curso (máx. 2) | En revisión (máx. 1) | Bloqueado | Hecho |
| :--- | :--- | :--- | :--- | :--- |
| *(Vacío)* | *(Vacío)* | *(Vacío)* | *(Vacío)* | T1-01, T1-02, T1-03, T1-04, T1-05, T1-06, T1-07, T1-08 |
