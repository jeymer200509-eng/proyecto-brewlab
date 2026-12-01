# Fase 0 (Puerta 0) — Constitución del Proyecto BrewLab

**Autor:** Jeymer Gómez Vera (Scrum Master y Developer)  
**Revisión académica (Product Owner):** Julián Barney Jaimes Rincón  
**Asignatura:** Desarrollo de Aplicaciones Empresariales — Unidades Tecnológicas de Santander (UTS)  
**Fecha base:** noviembre de 2026  

---

## 1. Propósito del Producto (Product Goal)
> «Que cada café registrado pueda prepararse con una receta reproducible, evaluarse sensorialmente y compararse con preparaciones anteriores para fundamentar mejoras».

---

## 2. Principios Rectores e Invariantes de Ingeniería

1. **Arquitectura MVC renderizada en servidor (Sin API REST):**
   - Toda la interacción con el navegador se realiza mediante páginas HTML renderizadas en el servidor (Servlets + JSP/JSTL), formularios `POST` y redirecciones `POST-Redirect-GET`.
   - No se exponen endpoints JSON/REST para el MVP.
2. **Autenticación JWT en cookie segura y CSRF obligatorio:**
   - El token JWT firmado con `HMAC-SHA256` (`HS256`) viaja exclusivamente en cookie `HttpOnly` (`SameSite=Strict`, `Secure` bajo HTTPS).
   - Ningún script en el navegador lee ni almacena el JWT (`localStorage` prohibido).
   - Todo formulario `POST` incluye y valida un token anti-CSRF de doble envío (`brewlab_csrf` + `_csrf`).
3. **Verificación de autorización en el servidor:**
   - El servidor valida identidad, estado activo de la cuenta, `token_version`, perfil (`USUARIO` o `ADMIN`) y propiedad (`user_id`) en cada petición, independientemente de lo que oculte la interfaz.
4. **Honestidad e integridad de datos (`null` ≠ `0`):**
   - Todo dato numérico o fecha desconocida (humedad, densidad, Agtron, TDS, dureza, alcalinidad, etc.) se persiste como `NULL` en SQL y se muestra como `—` en la interfaz, nunca como `0`.
   - Los días desde la fecha de tostión (`RoastAge`) se calculan dinámicamente frente a la fecha calendario local actual; jamás se almacenan estáticos ni se imponen ventanas arbitrarias de frescura.
5. **Privacidad y cumplimiento de la Ley 1581 de 2012:**
   - El prototipo opera con cuentas y datos ficticios de demostración académica marcados con `[DEMO]`.
   - Las contraseñas se almacenan con hash `PBKDF2WithHmacSHA256` + sal aleatoria.
   - El perfil `ADMIN` administra cuentas de prueba y consulta conteos agregados del sistema, sin alterar registros privados de cafés ni equipos de otros usuarios.

---

## 3. Instrucciones de Trabajo con Asistencia de IA (SDD)
- Ninguna historia se implementa sin requisito en notación **EARS** y criterio **Given / When / Then** aprobado en la especificación.
- Las pruebas automatizadas JUnit 5 deben ejecutarse sobre base de datos relacional limpia migrada por `SchemaMigrator` y comprobar la lógica real del servidor.
- Cualquier cambio futuro al alcance debe documentarse primero en la especificación (`Fase 8. Evolucionar`).
