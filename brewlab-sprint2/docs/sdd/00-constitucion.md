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

1. **Arquitectura MVC renderizada en servidor con Spring Boot (Sin API REST):**
   - Toda la interacción con el navegador se realiza mediante páginas HTML5 renderizadas con **Spring MVC + Thymeleaf**, formularios `POST` y redirecciones `POST-Redirect-GET`.
   - No se exponen endpoints JSON/REST para el MVP.
2. **Base de datos PostgreSQL externa (desacoplada del código fuente):**
   - La base de datos relacional (`brewlab_sprint2`) y sus tablas se crean y administran **por aparte** en el servidor **PostgreSQL 15** (mediante pgAdmin 4 o `psql`).
   - El proyecto Spring Boot no incrusta archivos de base de datos locales (`.mv.db`) ni scripts `.sql` dentro del repositorio del proyecto.
3. **Autenticación JWT en cookie segura y CSRF obligatorio:**
   - El token JWT firmado con `HMAC-SHA256` (`HS256`) viaja exclusivamente en cookie `HttpOnly` (`SameSite=Strict`, `Secure` bajo HTTPS).
   - Ningún script en el navegador lee ni almacena el JWT (`localStorage` prohibido).
   - Todo formulario `POST` valida protección anti-CSRF por cookie (`CookieCsrfTokenRepository`).
4. **Verificación de autorización en el servidor:**
   - Spring Security y los repositorios validan identidad, estado activo, `token_version`, perfil (`USUARIO` o `ADMIN`) y propiedad (`user_id`) en cada petición.
5. **Honestidad e integridad de datos (`null` ≠ `0`, previsto ≠ real):**
   - Todo dato numérico o fecha desconocida se persiste como `NULL` en PostgreSQL y se muestra como `—` en la interfaz, nunca como `0`.
   - Los días desde la fecha de tostión (`RoastAge`) y el ratio de preparación (`BrewRatio`) se calculan de forma determinista.
   - Cada sesión de preparación (`BrewSession`) guarda una instantánea inmutable de los parámetros previstos de la receta, separada de los valores reales medidos.
   - El cronómetro reconstruye el tiempo neto a partir de marcas temporales reales (`startedAt`, `pausedAt`, `accumulatedPauseMs`), nunca desde un contador incremental vulnerable a recargas.
6. **Privacidad y cumplimiento de la Ley 1581 de 2012:**
   - El prototipo opera con cuentas y datos ficticios de demostración académica marcados con `[DEMO]`.
   - Las contraseñas se almacenan con hash adaptativo `BCryptPasswordEncoder`.
