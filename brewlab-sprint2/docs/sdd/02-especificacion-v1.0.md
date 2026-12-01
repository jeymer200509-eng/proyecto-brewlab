# Fase 3 (Puerta 1) — Especificación de Requisitos v1.1 (EARS + Given/When/Then)

**Versión:** 1.1 (Sprint 1 + Sprint 2)  
**Alcance acumulado implementado y verificado:** **HU-01 a HU-14** (26 puntos).  
**Pendiente para Sprint 3:** **HU-15 a HU-20** (13 puntos — Catación, rueda propia, gráficos y comparación).

---

## Parte A — Historias del Sprint 1 (Conservadas y Verificadas)

- **HU-01:** Inicio de sesión con JWT `HS256` en cookie `brewlab_jwt` (`HttpOnly; SameSite=Strict`) y validación CSRF.
- **HU-02:** Cierre de sesión con incremento de `token_version` en PostgreSQL y revocación inmediata de tokens previos.
- **HU-03:** Gestión de cuentas de prueba y perfiles (`USUARIO` / `ADMIN`) por el Administrador en `/app/admin/usuarios`.
- **HU-04:** Control de acceso por perfil en Spring Security (`403 Forbidden` a `USUARIO` en `/app/admin/**`) y aislamiento estricto por `user_id`.
- **HU-05:** Registro de `CoffeeLot` con trazabilidad de origen, validaciones de dominio y preservación estricta de `NULL` (`—`).
- **HU-06:** Edición, listado, búsqueda, archivado y consulta de ficha de cafés propios.
- **HU-07:** Registro, edición, listado y eliminación de equipos (`molino`, `dripper`, `filtro`, `hervidor`, `balanza`, `refractometro`, `otro`) y perfiles de agua (`WaterProfile`).
- **HU-08:** Cálculo dinámico de días transcurridos desde la fecha de tostión (`RoastBatch.ageAt`) con advertencia ante fechas futuras.

---

## Parte B — Historias del Sprint 2 (Implementadas y Verificadas)

### HU-09 — Catálogo de métodos disponibles y parámetros base de receta
- **Rol:** Usuario (`USUARIO`)
- **Requisito EARS:**  
  *Cuando* un usuario autenticado acceda a `/app/recetas`, *el sistema deberá* mostrar el catálogo de métodos de preparación disponibles (V60, Kalita Wave, Chemex, AeroPress, Prensa Francesa, Origami y Clever Dripper) con sus parámetros base editables (dosis, agua, ratio `1:x` calculado, temperatura, molienda orientativa y rango de tiempo objetivo) junto con los métodos/drippers registrados en su inventario de equipos, permitiendo crear una receta editable con pasos o prellenar el formulario.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** un usuario autenticado, **When** abre `/app/recetas`, **Then** visualiza los 7 métodos base con sus parámetros y ratios calculados y puede generar una plantilla editable con un clic (`POST action=createFromPreset`).
  2. **Given** un usuario que seleccionó prellenar `Kalita Wave`, **When** se carga `/app/recetas?preset=kalita`, **Then** el formulario aparece prellenado con dosis `16 g`, agua `260 g` y temperatura `92 °C` totalmente editables.

### HU-10 — Creación, edición y duplicación de recetas vinculadas a café y método
- **Rol:** Usuario (`USUARIO`)
- **Requisito EARS:**  
  *Cuando* el usuario envíe una receta en `/app/recetas` (`action=saveRecipe`) con nombre, método, dosis `> 0` y agua total `> 0`, *el sistema deberá* calcular el ratio de forma determinista (`water_g / dose_g`, redondeado `HALF_UP` a 1 decimal como `1:x`), validar rangos de temperatura (`1..105 °C`) y tiempos (`min <= max`), vincular opcionalmente lote de café, lote de tostión, equipos y perfil de agua, y persistir el registro aislado por `user_id`.  
  *Cuando* el usuario duplique una receta (`action=duplicateRecipe`), *el sistema deberá* crear un nuevo UUID, incrementar el número de versión y copiar todos sus pasos ordenados.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** dosis `15 g` y agua `250 g`, **When** guarda la receta, **Then** el servidor calcula y muestra el ratio `1:16,7` con la fórmula explícita `agua total ÷ dosis`.
  2. **Given** dosis `0` o negativa, **When** intenta guardar, **Then** el servidor rechaza el guardado con mensaje de error en el campo `doseG` sin calcular división por cero.
  3. **Given** una receta perteneciente al Usuario A, **When** el Usuario B solicita `/app/recetas/detalle?id=<uuid>`, **Then** el servidor niega el acceso y redirige a `/app/recetas`.

### HU-11 — Definición y validación no bloqueante de pasos de vertido ordenados
- **Rol:** Usuario (`USUARIO`)
- **Requisito EARS:**  
  *Cuando* el usuario edite una receta en `/app/recetas/detalle`, *el sistema deberá* permitir agregar, editar, duplicar, reordenar (`↑`/`↓`) y eliminar pasos temporizados (`RecipeStep`) con tiempo de inicio en segundos, duración opcional, agua del paso, agua acumulada y tolerancia.  
  *En toda visualización de la receta*, *el sistema deberá* inspeccionar la coherencia de los pasos (tiempo regresivo, agua acumulada decreciente o diferencia entre la suma/acumulado y el agua total de la receta) y presentar avisos claros sin bloquear pruebas manuales.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** una receta de `250 g` con dos pasos que suman `200 g`, **When** consulta el detalle, **Then** el sistema muestra los pasos ordenados y un aviso visible de discrepancia entre suma de pasos (`200 g`) y agua total (`250 g`).
  2. **Given** dos pasos ordenados (`#1 Preinfusión`, `#2 Vertido principal`), **When** pulsa subir (`moveStepUp`) en el paso `#2`, **Then** la numeración se renormaliza en PostgreSQL pasando `#2` a ser `#1`.

### HU-12 — Preparación guiada con cronómetro basado en marcas temporales y paso activo
- **Rol:** Usuario (`USUARIO`)
- **Requisito EARS:**  
  *Cuando* el usuario inicie una preparación guiada en `/app/preparacion`, *el sistema deberá* persistir una instantánea inmutable de la receta (`planned_*` y `recipe_snapshot_json`), mostrar un cronómetro en JavaScript con dígitos tabulares reconstruido a partir de `startedAt`, `pausedAt`, `accumulatedPauseMs` y `serverNowEpochMs`, destacar el paso activo y permitir pausar, reanudar, completar etapas con agua real u omitir etapas con confirmación explícita.  
  *Si* el usuario recarga la página o cambia de pestaña durante una sesión activa o pausada, *el sistema deberá* reconstruir el tiempo neto exacto sin reiniciar ni inventar segundos y sin duplicar eventos (`idempotency_key`).
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** una sesión activa pausada a los `40 s` durante `30 s` y luego reanudada, **When** se consulta `30 s` después de reanudar, **Then** el tiempo neto calculado es `70 s` (`1:10`), excluyendo la pausa.
  2. **Given** una sesión activa con el paso `#1` completado, **When** se recarga `GET /app/preparacion?sessionId=...`, **Then** el paso `#1` aparece como registrado, el paso `#2` figura como etapa actual y el cronómetro continúa desde las marcas temporales del servidor.

### HU-13 — Registro de tiempo real, parámetros medidos, observaciones y corrección auditable
- **Rol:** Usuario (`USUARIO`)
- **Requisito EARS:**  
  *Cuando* el usuario finalice una sesión (`action=completeSession`), *el sistema deberá* registrar el tiempo total real (automático desde el cronómetro o ingresado manualmente), los parámetros reales medidos (`actualDoseG`, `actualWaterG`, `actualTemperatureC`, `actualGrindSetting`, `finalBeverageWeightG` opcional preservado como `NULL` si se omite) y las observaciones, manteniendo intacta la instantánea prevista.  
  *Si* el usuario corrige posteriormente una sesión finalizada (`action=correctSession`), *el sistema deberá* registrar un evento inmutable `SESSION_CORRECTION` con el motivo en `brew_events`.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** una receta prevista de `15 g / 250 g`, **When** el usuario finaliza la sesión registrando `15,2 g` reales, `255 g` de agua real, `188 s` y peso de bebida `221,5 g`, **Then** la tabla comparativa muestra simultáneamente los valores previstos intactos y los reales medidos.
  2. **Given** una sesión finalizada, **When** se guarda una corrección con motivo `"Ajuste de tara final"`, **Then** el nuevo valor real se actualiza y aparece un evento `Corrección auditable` en `brew_events`.

### HU-14 — Historial cronológico de sesiones asociadas a los cafés del usuario
- **Rol:** Usuario (`USUARIO`)
- **Requisito EARS:**  
  *Cuando* el usuario acceda a `/app/historial`, *el sistema deberá* listar cronológicamente (más reciente primero) sus sesiones de preparación asociadas a sus cafés y lotes de tostión, permitiendo filtrar por lote de café, método, estado y búsqueda textual, garantizando aislamiento estricto por `user_id`.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** sesiones registradas por el barista en distintos cafés y métodos, **When** filtra `/app/historial` por `coffeeLotId`, `method=V60` y `status=COMPLETED`, **Then** solo se muestran las sesiones coincidentes del propio usuario.
  2. **Given** sesiones privadas del barista, **When** otro usuario (incluso `ADMIN`) consulta `/app/historial`, **Then** no visualiza las sesiones del barista.

---

## Parte C — Historias Planificadas para Sprint 3 (30 de noviembre al 4 de diciembre)
- **HU-15:** Evaluación sensorial ligada a una preparación (atributos descriptivos y preferencia afectiva separada).
- **HU-16:** Explorador jerárquico propio de familias y descriptores sensoriales (sin copiar la rueda SCA/WCR).
- **HU-17:** Visualización de atributos en gráficos de perfil sensorial con ejes, unidad, escala y `N`.
- **HU-18:** Comparador de dos preparaciones de un mismo café advirtiendo datos faltantes o múltiples variables cambiadas.
- **HU-19:** Ficha consolidada de café, receta, preparación y catación.
- **HU-20:** Revisión del estado funcional general y cuentas de prueba por el Administrador para cierre de entrega.
