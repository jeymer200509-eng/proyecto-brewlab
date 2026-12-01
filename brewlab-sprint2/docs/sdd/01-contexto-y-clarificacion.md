# Fases 1 y 2 — Contexto, Actores y Clarificación del Alcance (Sprint 2)

## 1. Problema que Resuelve BrewLab
En la práctica diaria de preparación de café de especialidad, los datos del origen y tueste del grano, la configuración de molinos y métodos, las recetas de vertido y los tiempos reales de extracción quedan dispersos en notas sueltas, impidiendo reproducir una receta o auditar el historial de preparaciones.

## 2. Actores y Perfiles del Sistema (Tabla 2 del Plan de Trabajo)

| Perfil | Código Técnico | Capacidades Permitidas (Sprint 1 + Sprint 2) | Restricciones de Seguridad |
| :--- | :--- | :--- | :--- |
| **Usuario (barista / catador)** | `USUARIO` | Inicia y cierra sesión JWT; gestiona sus cafés, lotes de tostión, equipos y perfiles de agua; consulta el catálogo de métodos base; crea, edita y duplica recetas con pasos de vertido ordenados; ejecuta preparaciones guiadas con cronómetro; registra datos reales, correcciones auditables y consulta su historial cronológico filtrable. | No puede acceder a rutas `/app/admin/*` (HTTP `403`). No ve ni modifica registros de otros usuarios (`WHERE user_id = ?`). |
| **Administrador** | `ADMIN` | Gestiona cuentas de prueba, crea usuarios asignando perfil (`USUARIO` / `ADMIN`), activa o desactiva cuentas (revocando su JWT al desactivar) y consulta conteos globales del sistema. | No altera ni consulta registros privados de cafés, recetas ni preparaciones de otros usuarios sin autorización. No puede desactivarse ni retirarse su propio rol en sesión. |

## 3. Decisiones de Clarificación (Sprint 1 + Sprint 2)
1. **Separación `CoffeeLot` vs `RoastBatch` (HU-05, HU-08):** Un mismo lote de café verde admite múltiples tostiones con fechas distintas; los días desde tostión se calculan dinámicamente respecto a `America/Bogota`, con advertencia si la fecha es futura.
2. **Catálogo editable de métodos (HU-09):** `BrewMethodCatalog` ofrece 7 métodos de referencia (V60, Kalita Wave, Chemex, AeroPress, Prensa Francesa, Origami y Clever Dripper) con parámetros base editables y ratio calculado, presentados siempre como puntos de partida ilustrativos, nunca como receta universal.
3. **Coherencia no bloqueante de pasos (HU-11):** Al evaluar los pasos ordenados de una receta, BrewLab avisa si el agua acumulada disminuye, si un paso inicia antes del anterior o si la suma de vertidos difiere del agua total, pero permite continuar con pruebas manuales.
4. **Instantánea inmutable + cronómetro por marcas temporales (HU-12, HU-13):** Al iniciar una `BrewSession`, se copian los parámetros y pasos previstos (`recipe_snapshot_json`). Así, editar la receta después nunca altera sesiones históricas. El tiempo transcurrido se reconstruye como `referencia - startedAt - accumulatedPauseMs`; al pausar, el reloj se congela en `pausedAt` y la recarga de página o cambio de pestaña recupera el tiempo exacto sin duplicar eventos (protegidos por `idempotency_key`).
5. **Base de datos PostgreSQL externa:** En respuesta a la revisión académica, el proyecto se conecta directamente al servidor PostgreSQL 15 creado por aparte, sin archivos `.db` ni scripts `.sql` dentro de la carpeta del proyecto.
6. **Alcance acumulado del Sprint 2:** Implementa y verifica **HU-01 a HU-14** (26 puntos acumulados: 13 del Sprint 1 + 13 del Sprint 2). Las historias **HU-15 a HU-20** quedan planificadas para el Sprint 3.
