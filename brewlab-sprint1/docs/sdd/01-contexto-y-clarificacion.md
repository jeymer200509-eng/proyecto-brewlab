# Fases 1 y 2 — Contexto, Actores y Clarificación del Alcance

## 1. Problema que Resuelve BrewLab
En la práctica diaria de preparación de café de especialidad, los datos del origen y tueste del grano, la configuración de molinos y métodos de preparación, las variables de extracción y las notas de catación quedan dispersos en notas sueltas o planillas inconexas, impidiendo comparar resultados con trazabilidad.

## 2. Actores y Perfiles del Sistema (Tabla 2 del Plan de Trabajo)

| Perfil | Código Técnico | Capacidades Permitidas | Restricciones de Seguridad |
| :--- | :--- | :--- | :--- |
| **Usuario (barista / catador)** | `USUARIO` | Inicia y cierra sesión JWT; registra, edita, lista, busca, archiva y consulta sus cafés y lotes de tostión; consulta días transcurridos desde tostión; registra, edita, lista y elimina sus molinos, métodos/equipos y perfiles de agua. | No puede acceder a rutas `/app/admin/*` (HTTP `403`). No ve ni modifica registros de otros usuarios (`WHERE user_id = ?`). |
| **Administrador** | `ADMIN` | Gestiona cuentas de prueba, crea usuarios asignando perfil (`USUARIO` / `ADMIN`), activa o desactiva cuentas (revocando su JWT al desactivar) y consulta conteos globales del sistema. | No altera ni consulta registros privados de cafés o equipos de otros usuarios sin autorización. No puede desactivarse ni retirarse su propio rol en sesión. |

## 3. Decisiones de Clarificación (Sprint 1)
1. **Separación `CoffeeLot` vs `RoastBatch`:** Un mismo lote de café verde (`CoffeeLot`) puede tener múltiples eventos de tostión (`RoastBatch`) con fechas y perfiles distintos. El cálculo de días desde la tostión (**HU-08**) se aplica sobre cada `RoastBatch` respecto a la fecha local (`America/Bogota`).
2. **Fecha futura de tostión:** Si un usuario introduce una fecha de tostión posterior a hoy, el sistema no pierde el registro, pero clasifica `RoastAge.Status.FUTURE_DATE` y muestra una advertencia visible.
3. **Revocación real al cerrar sesión o desactivar cuenta:** Cada cuenta mantiene un campo `token_version`. Al cerrar sesión (**HU-02**) o cuando el Administrador desactiva una cuenta (**HU-03**), `token_version` se incrementa en la base de datos y la validación del JWT en `JwtAuthFilter` rechaza cualquier token previo aunque no haya expirado por tiempo.
4. **Autoregistro controlado:** El formulario público `/auth/registro` solo crea cuentas con perfil `USUARIO`. La creación o promoción de cuentas `ADMIN` es atribución exclusiva del perfil `ADMIN` en `/app/admin/usuarios`.
5. **Alcance estricto del Sprint 1:** Este entregable implementa y verifica las historias **HU-01 a HU-08** (13 puntos). Las historias **HU-09 a HU-14** (Sprint 2) y **HU-15 a HU-20** (Sprint 3) quedan especificadas en la Especificación v1.0 para su ejecución planificada.
