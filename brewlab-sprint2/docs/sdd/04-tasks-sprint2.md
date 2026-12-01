# Fase 5 (Puerta 3) — Desglose de Tareas y Tablero Kanban del Sprint 2

**Sprint 2:** 23 al 27 de noviembre de 2026  
**Puntos de Historia:** 13 (Acumulado Sprint 1 + Sprint 2: 26 puntos)  
**Carga Estimada:** 22 horas (Jeymer Gómez Vera)

---

## 1. Lista de Tareas (tasks-sprint2.md)

| ID | Tarea | Historia(s) | Horas Est. | Estado |
| :--- | :--- | :--- | :--- | :--- |
| **T2-01** | Configurar proyecto independiente `brewlab-sprint2` en Spring Boot `4.1.2` conectado directamente a **PostgreSQL 15 externo** (sin archivos `.db` ni scripts `.sql` en el proyecto) conservando HU-01..HU-08. | Base + HU-01..HU-08 | 3 h | Hecho |
| **T2-02** | Implementar catálogo editable de métodos de preparación (`BrewMethodCatalog`, 7 métodos base) y sección visual en `/app/recetas`. | HU-09 | 2 h | Hecho |
| **T2-03** | Implementar modelo `Recipe`, cálculo determinista `BrewRatio` (`1:x`), validadores `RecipeValidators`, `RecipeRepository` y `RecipeController` (CRUD + duplicación + aislamiento `user_id`). | HU-10 | 4 h | Hecho |
| **T2-04** | Implementar gestión de pasos de vertido ordenados (`RecipeStep`: crear, editar, duplicar, reordenar `↑/↓`, eliminar) y avisos de coherencia no bloqueantes en `/app/recetas/detalle`. | HU-11 | 3 h | Hecho |
| **T2-05** | Implementar motor `BrewTimerEngine`, `BrewSession`, `BrewEvent`, `BrewSessionRepository` (idempotencia + instantánea inmutable) y cronómetro JS basado en marcas temporales en `/app/preparacion`. | HU-12 | 5 h | Hecho |
| **T2-06** | Implementar registro de tiempo real, valores medidos separados de previstos, observaciones y correcciones auditables (`SESSION_CORRECTION`). | HU-13 | 2 h | Hecho |
| **T2-07** | Implementar vista dedicada de historial cronológico filtrable (`/app/historial`) por café, método, estado y búsqueda textual, con accesos desde el Dashboard y ficha de café. | HU-14 | 2 h | Hecho |
| **T2-08** | Ejecutar pruebas unitarias (`Sprint2DomainCalcTest`) y de integración `@SpringBootTest` + `MockMvc` (`Sprint2SpringBootAcceptanceTest` HU-01..HU-14), documentación SDD y guía externa de PostgreSQL. | HU-01..HU-14 | 1 h | Hecho |
| **Total** | | **13 puntos (Sprint 2)** | **22 h** | **Completado** |

---

## 2. Tablero Kanban del Sprint 2 (Cierre)

| Por hacer | En curso (máx. 2) | En revisión (máx. 1) | Bloqueado | Hecho |
| :--- | :--- | :--- | :--- | :--- |
| *(Vacío)* | *(Vacío)* | *(Vacío)* | *(Vacío)* | T2-01, T2-02, T2-03, T2-04, T2-05, T2-06, T2-07, T2-08 |
