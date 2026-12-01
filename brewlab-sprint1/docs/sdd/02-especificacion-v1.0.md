# Fase 3 (Puerta 1) — Especificación de Requisitos v1.0 (EARS + Given/When/Then)

**Versión:** 1.0  
**Alcance completo del producto:** 20 Historias de Usuario (HU-01 a HU-20) distribuidas en 3 sprints.  
**Entregable actual (Sprint 1):** Implementación y verificación funcional completa de **HU-01 a HU-08**.

---

## Parte A — Historias y Requisitos del Sprint 1 (Implementados y Verificados)

### HU-01 — Inicio de sesión con JWT en cookie segura
- **Rol:** Usuario / Administrador
- **Requisito EARS:**  
  *Cuando* un usuario registrado y activo envíe credenciales válidas mediante `POST /auth/login` con token CSRF válido, *el sistema deberá* emitir un JWT firmado con `HS256` que incluya su identificador, correo, perfil y `token_version`, almacenarlo en la cookie `brewlab_jwt` con atributos `HttpOnly; SameSite=Strict` (y `Secure` en HTTPS) y redirigir a `/app/inicio`.  
  *Si* las credenciales son inválidas o la cuenta está desactivada, *el sistema deberá* rechazar el acceso sin emitir cookie JWT e informar el motivo.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** una cuenta activa `barista@brewlab.co`, **When** envía correo y contraseña correctos con `_csrf` válido, **Then** recibe la cookie `brewlab_jwt` marcada `HttpOnly` y accede a `/app/inicio`.
  2. **Given** una contraseña incorrecta o una cuenta desactivada (`active = false`), **When** intenta iniciar sesión, **Then** permanece en `/auth/login`, no recibe cookie `brewlab_jwt` y visualiza un mensaje de error claro.

### HU-02 — Cierre de sesión e invalidación de cookie y token
- **Rol:** Usuario / Administrador
- **Requisito EARS:**  
  *Cuando* un usuario autenticado envíe `POST /auth/salir` con token CSRF válido, *el sistema deberá* incrementar el campo `token_version` del usuario en la base de datos, expirar la cookie `brewlab_jwt` (`Max-Age=0`) y redirigir a `/auth/login`.  
  *Mientras* exista un JWT emitido con una versión anterior a `token_version`, *el sistema deberá* rechazar cualquier petición protegida con dicho token.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** una sesión JWT válida, **When** el usuario pulsa "Cerrar sesión JWT", **Then** `token_version` aumenta en BD, `brewlab_jwt` se limpia y al intentar entrar a `/app/inicio` el servidor redirige a `/auth/login`.
  2. **Given** una copia del JWT anterior al cierre de sesión, **When** se reenvía al servidor, **Then** `JwtAuthFilter` detecta que `tv` del token no coincide con `token_version` actual y niega el acceso.

### HU-03 — Gestión de cuentas de prueba y perfiles por Administrador
- **Rol:** Administrador (`ADMIN`)
- **Requisito EARS:**  
  *Cuando* un usuario con perfil `ADMIN` acceda a `/app/admin/usuarios`, *el sistema deberá* permitirle listar las cuentas del sistema, crear cuentas nuevas asignando su perfil (`USUARIO` o `ADMIN`), cambiar el perfil de una cuenta existente y activar o desactivar cuentas.  
  *Cuando* el Administrador desactive una cuenta, *el sistema deberá* incrementar simultáneamente su `token_version` para invalidar sesiones activas.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** un Administrador autenticado, **When** crea una cuenta de prueba con perfil `USUARIO` o `ADMIN`, **Then** el usuario queda persistido en `users` con contraseña derivada por PBKDF2 y puede iniciar sesión si está activo.
  2. **Given** una cuenta activa con sesión JWT en curso, **When** el Administrador la desactiva, **Then** su campo `active` pasa a `false`, `token_version` se incrementa y la cuenta no puede acceder ni iniciar sesión hasta ser reactivada.

### HU-04 — Control de acceso por perfil y aislamiento de datos en servidor
- **Rol:** Cualquier perfil
- **Requisito EARS:**  
  *En todo momento*, el servidor deberá verificar la validez del JWT y el perfil autorizado antes de despachar rutas `/app/*`; *si* un usuario con perfil `USUARIO` solicita `/app/admin/*` (por URL directa o formulario manipulado), *el sistema deberá* responder con estado HTTP `403 Forbidden`.  
  *En toda consulta o modificación* de cafés, lotes de tostión, equipos y perfiles de agua, *el sistema deberá* filtrar estrictamente por el `user_id` del usuario autenticado.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** un usuario autenticado con rol `USUARIO`, **When** solicita directamente `GET` o `POST` a `/app/admin/usuarios`, **Then** el servidor responde `403 Forbidden` y la barra lateral no muestra la opción de administración.
  2. **Given** un café o equipo creado por el Usuario A, **When** el Usuario B solicita listar o consultar el detalle por su UUID, **Then** el sistema no retorna ni permite modificar los registros del Usuario A.

### HU-05 — Registro de café y trazabilidad de origen
- **Rol:** Usuario
- **Requisito EARS:**  
  *Cuando* un usuario autenticado envíe el formulario de nuevo café (`POST /app/cafes`, `action=saveLot`) con código y nombre obligatorios y campos opcionales válidos, *el sistema deberá* validar el dominio (altitudes no negativas con `min <= max`, humedad `> 0` y `<= 40`, densidad `> 0`), preservar los campos vacíos como `NULL` y persistir el `CoffeeLot` asociado a su `user_id`.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** un usuario autenticado, **When** registra un lote con código `COL-HUI-01`, nombre, país, variedad `Pink Bourbon` y proceso `Lavado`, dejando humedad y densidad en blanco, **Then** el lote se guarda con `moisture_pct = NULL` y `density = NULL` y la ficha muestra `—` en dichos campos.
  2. **Given** un formulario con altitud mínima `2000` y máxima `1500`, **When** intenta guardar, **Then** se rechaza el guardado con mensaje de error por campo sin perder lo ingresado.

### HU-06 — Edición, listado, búsqueda, archivado y consulta de cafés
- **Rol:** Usuario
- **Requisito EARS:**  
  *Cuando* el usuario visite `/app/cafes` o `/app/cafes/lote?id=...`, *el sistema deberá* listar sus propios lotes filtrando opcionalmente por texto (código, nombre, origen, finca, productor, variedad o proceso) y estado de archivado, permitir editar los atributos del lote y archivar/restaurar sin borrado físico destructivo.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** lotes registrados por el usuario, **When** busca por `"Pink Bourbon"` o `"Huila"`, **Then** solo se muestran los lotes coincidentes del propio usuario.
  2. **Given** un lote existente, **When** el usuario edita su variedad o archiva el lote, **Then** los cambios persisten en la base de datos y el lote archivado se oculta de la lista principal salvo que marque "Incluir archivados".

### HU-07 — Registro y gestión de molino, método y equipos de preparación
- **Rol:** Usuario
- **Requisito EARS:**  
  *Cuando* el usuario envíe formularios en `/app/equipos`, *el sistema deberá* permitir registrar, editar, listar y eliminar sus equipos (`molino`, `dripper`/método, `filtro`, `hervidor`, `balanza`, `refractometro`, `otro`) y perfiles de agua (`WaterProfile`), preservando valores numéricos ausentes como `NULL` (`—`).
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** un usuario autenticado en `/app/equipos`, **When** registra un molino (`Comandante C40 MK4`, escala `Clics 1–40`) y un método (`Hario V60 02`), **Then** ambos aparecen en su inventario y pueden editarse o eliminarse.
  2. **Given** un perfil de agua con TDS `85` y alcalinidad vacía, **When** guarda el perfil, **Then** `alkalinity_kh` se almacena como `NULL` y se visualiza como `—`.

### HU-08 — Consulta dinámica de días transcurridos desde la fecha de tostión
- **Rol:** Usuario
- **Requisito EARS:**  
  *Cuando* se consulte el listado de cafés (`/app/cafes`) o la ficha de un café (`/app/cafes/lote`), *el sistema deberá* calcular dinámicamente `ChronoUnit.DAYS.between(roastDate, today)` respecto a la fecha local actual (`America/Bogota`) para cada `RoastBatch` asociado; *si* `roastDate` es posterior a hoy, *el sistema deberá* emitir estado `FUTURE_DATE` y mostrar una advertencia visible.
- **Criterios de Aceptación (Given / When / Then):**
  1. **Given** un `RoastBatch` con fecha de tostión igual a hace 9 días y otro tostado hoy, **When** se consultan en `/app/cafes/lote`, **Then** muestran respectivamente `9 días desde tostión` y `0 días desde tostión`.
  2. **Given** un `RoastBatch` registrado con fecha futura (`today + 2`), **When** se guarda y visualiza, **Then** el sistema muestra una advertencia de fecha futura sin ocultar el registro.

---

## Parte B — Historias Planificadas para Sprints 2 y 3 (Especificación de Referencia v1.0)

*Nota de alcance:* Estas historias forman parte de la Especificación v1.0 del producto completo (Puerta 1) y **no** se implementan en el entregable del Sprint 1 (`brewlab-sprint1`):

### Sprint 2 (13 pts — 23 al 27 de noviembre)
- **HU-09 (Usuario):** Consultar métodos disponibles y sus parámetros base de receta (`Given` métodos registrados, `When` abre Recetas, `Then` visualiza parámetros y ratio calculado).
- **HU-10 (Usuario):** Crear recetas vinculadas a café y método con dosis, agua, temperatura y molienda (`When` guarda receta con `dose_g > 0` y `water_g > 0`, `Then` calcula ratio `water_g / dose_g` de forma determinista).
- **HU-11 (Usuario):** Definir pasos de vertido ordenados con tiempo de inicio y cantidad acumulada (`Then` valida coherencia no bloqueante entre suma de agua y pasos).
- **HU-12 (Usuario):** Seguir instrucciones de preparación guiada con cronómetro JavaScript y paso activo (`When` inicia o recarga la página, `Then` reconstruye el tiempo exacto a partir de `startedAt`, `pausedAt` y `accumulatedPauseMs`).
- **HU-13 (Usuario):** Registrar el tiempo real de finalización, parámetros medidos y observaciones de la preparación.
- **HU-14 (Usuario):** Consultar el historial cronológico de sesiones de preparación asociadas a sus cafés.

### Sprint 3 (13 pts — 30 de noviembre al 4 de diciembre)
- **HU-15 (Usuario):** Registrar evaluación sensorial ligada a una preparación (aroma, sabor, acidez, dulzor, cuerpo, posgusto, preferencia separada y observaciones).
- **HU-16 (Usuario):** Seleccionar categorías y descriptores sensoriales propios sin reproducir ni modificar la rueda oficial SCA/WCR.
- **HU-17 (Usuario):** Visualizar atributos sensoriales en gráficos propios de perfil sensorial.
- **HU-18 (Usuario):** Comparar dos preparaciones de un mismo café indicando cuando no existan datos suficientes o cambien múltiples variables simultáneamente.
- **HU-19 (Usuario):** Consultar una ficha consolidada de café, receta, preparación y catación.
- **HU-20 (Administrador):** Revisar estado funcional general del sistema y cuentas de prueba para cierre de entrega.
