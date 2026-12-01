# BrewLab — Entregable Sprint 1 (Spring Boot · `spring.io`)

> **Alcance estricto:** Este proyecto independiente en **Spring Boot (`spring.io`)** contiene **únicamente** lo especificado en el **Sprint 1** del Plan de Trabajo (*«Especificación v1.0, acceso JWT, roles, biblioteca de cafés y equipos»*, **HU-01 a HU-08**, 13 puntos). El proyecto anterior en la raíz del repositorio permanece intacto.

---

## 1. Pila Tecnológica (`spring.io` + Plan de Trabajo)

- **Spring Boot `4.1.2` / Java 21** con Tomcat embebido (`@SpringBootApplication` en `BrewLabSprint1Application`).
- **Spring MVC (`spring-boot-starter-webmvc`):** controladores `@Controller` con formularios `POST` y redirecciones `POST-Redirect-GET` (sin API REST).
- **Thymeleaf (`spring-boot-starter-thymeleaf`):** plantillas HTML5 renderizadas en el servidor (`src/main/resources/templates/`).
- **Spring Security (`spring-boot-starter-security`):** sesión `STATELESS`, autenticación JWT (`HS256`) en cookie `HttpOnly; SameSite=Strict` (`JwtCookieAuthenticationFilter`), contraseñas `BCryptPasswordEncoder`, protección CSRF por cookie (`CookieCsrfTokenRepository`) y autorización por roles (`ROLE_USUARIO` / `ROLE_ADMIN`).
- **Persistencia SQL (`spring-boot-starter-jdbc` + HikariCP):** soporte primario para **PostgreSQL** (`jdbc:postgresql://localhost:5432/brewlab_sprint1`) y respaldo SQL relacional local automático en disco (`./data/brewlab_sprint1_db`, modo compatible PostgreSQL) cuando no hay servidor PostgreSQL local encendido, con migraciones versionadas `V001` a `V003`.

---

## 2. Qué incluye este entregable del Sprint 1

1. **Documentación SDD (Fases 0 a 7) en `docs/sdd/`:**
   - [00-constitucion.md](docs/sdd/00-constitucion.md) — Constitución y principios del proyecto (Puerta 0).
   - [01-contexto-y-clarificacion.md](docs/sdd/01-contexto-y-clarificacion.md) — Actores, perfiles y clarificación de reglas (Fases 1 y 2).
   - [02-especificacion-v1.0.md](docs/sdd/02-especificacion-v1.0.md) — Especificación v1.0 con las 20 historias (HU-01 a HU-20), requisitos **EARS** y criterios **Given / When / Then** (Puerta 1).
   - [03-plan-tecnico-adr.md](docs/sdd/03-plan-tecnico-adr.md) — Decisiones de arquitectura (ADR), esquema SQL `V001..V003` y rutas Spring MVC (Puerta 2).
   - [04-tasks-sprint1.md](docs/sdd/04-tasks-sprint1.md) — Tareas estimadas del Sprint 1 (22 h) y tablero Kanban (Puerta 3).
   - [05-trazabilidad-y-pruebas-sprint1.md](docs/sdd/05-trazabilidad-y-pruebas-sprint1.md) — Matriz de trazabilidad HU-01..HU-08 y actas de Review/Retrospective (Fases 6 y 7).

2. **Módulos Implementados (HU-01 a HU-08):**
   - **HU-01 y HU-02 (`AuthController`, `/auth/login`, `/auth/registro`, `/auth/salir`):** Inicio y cierre de sesión con JWT `HS256` en cookie `HttpOnly; SameSite=Strict`, revocación inmediata vía `token_version` y protección CSRF.
   - **HU-03 y HU-04 (`AdminUsersController`, `SecurityConfig`, `/app/admin/usuarios`):** Gestión de cuentas de prueba y perfiles (`USUARIO` y `ADMIN`). Spring Security bloquea con HTTP `403` el acceso de usuarios estándar a rutas `/app/admin/**` y los repositorios aíslan datos por `user_id`.
   - **HU-05, HU-06 y HU-08 (`CoffeeLibraryController`, `/app/cafes`, `/app/cafes/lote`):** CRUD, búsqueda y archivado de cafés (`CoffeeLot`) y lotes de tostión (`RoastBatch`), preservando valores vacíos como `NULL` (`—`) y calculando dinámicamente los días transcurridos desde la fecha de tostión (`RoastAge`), con advertencia en fechas futuras.
   - **HU-07 (`EquipmentWaterController`, `/app/equipos`):** CRUD de molinos, métodos/drippers, otros equipos y perfiles de agua aislados por usuario.

---

## 3. Cuentas de Demostración Académica `[DEMO]`

Al arrancar, `Sprint1DemoSeeder` (`ApplicationRunner`) siembra automáticamente estas cuentas de prueba (Ley 1581 de 2012):

| Perfil | Correo | Contraseña | Propósito |
| :--- | :--- | :--- | :--- |
| **Usuario (Barista / Catador)** | `barista@brewlab.co` | `CafeEspecial2026!` | Incluye 2 lotes `[DEMO]`, 3 tostiones con edades distintas, 3 equipos y 1 perfil de agua. |
| **Administrador** | `admin@brewlab.co` | `AdminBrew2026!` | Gestiona cuentas de prueba, perfiles y activación/desactivación en `/app/admin/usuarios`. |

---

## 4. Cómo Compilar, Probar y Ejecutar

```powershell
# Desde la carpeta brewlab-sprint1\
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"

# 1. Ejecutar pruebas de integración (@SpringBootTest + MockMvc) y empaquetar JAR
.\mvnw.cmd test package

# 2. Iniciar la aplicación Spring Boot en http://localhost:8080/
.\mvnw.cmd spring-boot:run
```

También puedes ejecutar directamente el JAR generado:
```powershell
java -jar target\brewlab-sprint1-1.0.0-SPRINT1.jar
```
Luego abre en tu navegador: `http://localhost:8080/auth/login`.
