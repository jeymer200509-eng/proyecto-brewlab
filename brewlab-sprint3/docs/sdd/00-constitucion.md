# Fase 0 (Puerta 0) — Constitución del Proyecto BrewLab (v1.0.0)

**Autor:** Jeymer Gómez Vera (Scrum Master y Developer)  
**Revisión académica (Product Owner):** Julián Barney Jaimes Rincón  
**Asignatura:** Desarrollo de Aplicaciones Empresariales — Unidades Tecnológicas de Santander (UTS)  
**Versión Final:** v1.0.0 (diciembre de 2026)

---

## 1. Propósito del Producto (Product Goal)
> «Que cada café registrado pueda prepararse con una receta reproducible, evaluarse sensorialmente y compararse con preparaciones anteriores para fundamentar mejoras».

## 2. Principios Rectores Verificados en v1.0.0
1. **Arquitectura Spring MVC + Thymeleaf renderizada en servidor (sin API REST).**
2. **Base de datos PostgreSQL 15 externa desacoplada** (cero archivos `.sql` o `.db` dentro del proyecto).
3. **Seguridad JWT `HS256` en cookie `HttpOnly; SameSite=Strict` + `token_version` + CSRF + RBAC (`403`) + aislamiento `user_id`.**
4. **Honestidad científica (`null ≠ 0`, previsto ≠ real, rueda sensorial original `brewlab-v1.0` sin copiar SCA/WCR, correlación ≠ causalidad).**
5. **Cumplimiento Ley 1581 de 2012:** datos `[DEMO]` ficticios, contraseñas `BCrypt`, panel `ADMIN` limitado a conteos agregados y cuentas de prueba.
