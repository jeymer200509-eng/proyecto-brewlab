# Fase 3 (Puerta 1) — Especificación Completa de Requisitos v1.2 (HU-01 a HU-20)

**Versión:** 1.2 (Entrega Final — Sprints 1, 2 y 3 completados)  
**Alcance verificado:** **20 de 20 Historias de Usuario (39 puntos)** + Portada Pública (`GET /`).

---

## Resumen de Sprints 1 y 2 (Conservados y Verificados)
- **Sprint 1 (`HU-01`..`HU-08`, 13 pts):** Acceso JWT en cookie `HttpOnly; SameSite=Strict` con revocación vía `token_version` y CSRF, gestión de cuentas `ADMIN`, autorización en servidor `403` + aislamiento `user_id`, Biblioteca de Cafés (`CoffeeLot` + `RoastBatch` + `RoastAge` dinámico) y Equipos/Agua.
- **Sprint 2 (`HU-09`..`HU-14`, 13 pts):** Catálogo de 7 métodos editables, Recetas con `BrewRatio` determinista (`1:x`), Pasos de vertido ordenados con avisos de coherencia no bloqueantes, Preparación guiada con cronómetro JS por marcas temporales, registro de valores reales separados de la instantánea prevista, correcciones auditables e Historial cronológico filtrable.

---

## Parte C — Requisitos Detallados del Sprint 3 (Implementados y Verificados)

### HU-15 — Evaluación sensorial ligada a una preparación
- **Requisito EARS:** *Cuando* un usuario autenticado envíe una evaluación en `POST /app/catacion` (`action=createAssessment`), *el sistema deberá* persistir los atributos descriptivos (aroma, sabor, acidez, dulzor, amargor, cuerpo, posgusto, balance) conservando los campos vacíos como `NULL`, almacenar la preferencia afectiva en una tabla y bloque separado (`preference_records`), vincular opcionalmente `BrewSession`, `CoffeeLot` y `RoastBatch`, y declarar explícitamente que se trata de una evaluación personal simplificada (no formulario oficial SCA/CVA).
- **Given / When / Then:** **Given** una sesión completada y un formulario con `bitterness` vacío y `overallLiking=8.5`, **When** guarda la catación, **Then** `bitterness` queda `NULL` (`—`), `preference_records` almacena el agrado por separado y la evaluación queda aislada por `user_id`.

### HU-16 — Selección jerárquica de familias y descriptores propios
- **Requisito EARS:** *En todo momento* en `/app/catacion`, *el sistema deberá* presentar una rueda concéntrica SVG original y una lista buscable accesible por teclado con la taxonomía propia versionada `brewlab-v1.0` (Familia → Subfamilia → Descriptor, sin reproducir ni modificar la rueda oficial SCA/WCR), permitiendo asignar intensidad independiente por descriptor y crear descriptores personalizados del usuario marcados como propios.
- **Given / When / Then:** **Given** el explorador en `/app/catacion`, **When** el usuario filtra por sector o búsqueda y crea un descriptor personalizado `"Lulo santandereano"`, **Then** queda persistido con `is_custom=true` y disponible únicamente para su cuenta.

### HU-17 — Gráficos propios de perfil sensorial
- **Requisito EARS:** *Cuando* existan evaluaciones sensoriales con al menos 3 atributos medidos y escala coherente, *el sistema deberá* renderizar un gráfico radar SVG propio indicando ejes, escala, unidad, leyenda y tamaño de muestra `N`, acompañado de vista de barras y tabla fuente, sin dibujar jamás `NULL` como `0`.
- **Given / When / Then:** **Given** una catación con menos de 3 atributos o dos cataciones con escalas distintas (`1-5` vs `0-10`), **When** se genera el gráfico, **Then** el sistema deshabilita el polígono radar y explica el motivo metodológico manteniendo visible la tabla de datos.

### HU-18 — Comparación de dos preparaciones de un mismo café
- **Requisito EARS:** *Cuando* el usuario seleccione sesiones en `/app/analisis`, *el sistema deberá* comparar parámetros previstos, reales, contexto y evaluaciones sensoriales; *si* hay menos de 2 sesiones, *el sistema deberá* advertir datos insuficientes; *si* difieren el lote, el tueste o cambian múltiples variables simultáneamente, *el sistema deberá* mostrar advertencias explícitas evitando presentar correlación como causalidad.
- **Given / When / Then:** **Given** dos sesiones del mismo lote variando solo molienda, **When** se comparan en `/app/analisis`, **Then** se muestra la tabla lado a lado, la superposición radar SVG y las hipótesis orientativas; **When** se selecciona solo 1 sesión, **Then** advierte `"Datos insuficientes para comparar"`.

### HU-19 — Ficha consolidada de café, receta, preparación y catación
- **Requisito EARS:** *Cuando* el usuario acceda a `/app/ficha?coffeeLotId=...`, *el sistema deberá* consolidar en una sola vista imprimible la identidad del lote, sus tostiones con edad dinámica, recetas vinculadas, sesiones ejecutadas y evaluaciones sensoriales con gráfico radar propio.
- **Given / When / Then:** **Given** el lote `DEMO-HUI-01`, **When** abre `/app/ficha`, **Then** visualiza los 4 bloques trazables completos y el botón de impresión/PDF.

### HU-20 — Revisión del estado funcional general y cuentas de prueba por Administrador
- **Requisito EARS:** *Cuando* un `ADMIN` acceda a `/app/admin/estado`, *el sistema deberá* verificar la conectividad real con PostgreSQL 15, validar el acceso y conteos agregados de las 15 tablas (sin exponer registros privados de usuarios), listar las cuentas de prueba y presentar el checklist de entrega final; *si* un `USUARIO` solicita `/app/admin/estado`, *el sistema deberá* responder HTTP `403 Forbidden`.
- **Given / When / Then:** **Given** un `USUARIO` estándar, **When** solicita `GET /app/admin/estado`, **Then** recibe `403`; **Given** un `ADMIN`, **When** solicita `GET /app/admin/estado`, **Then** visualiza `15 / 15 operativas` y el checklist de cierre v1.0.0.
