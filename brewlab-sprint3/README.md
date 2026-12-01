# BrewLab v1.0.0 — Entrega Final (Sprint 3 · Spring Boot + PostgreSQL 15)

> **Versión final completa:** Este proyecto **Spring Boot 4.1.2 (`spring.io`)** integra las **20 Historias de Usuario (`HU-01` a `HU-20`, 39 puntos)** definidas en el Plan de Trabajo (Sprints 1, 2 y 3), además de una **Landing Page pública** (`GET /`) coherente con la estética *Scientific Immersion*.  
> **Base de datos PostgreSQL 15 desacoplada:** La base de datos (`brewlab_sprint3`) y sus 15 tablas se crean por aparte en **PostgreSQL 15** (puerto `5434`). Este proyecto **no contiene archivos `.sql` ni bases de datos embebidas `.db`**.

---

## 1. Pila Tecnológica (`spring.io` + Plan de Trabajo)

- **Java 21 + Spring Boot `4.1.2`** con Tomcat embebido (`BrewLabApplication`).
- **Spring MVC + Thymeleaf:** páginas HTML5 renderizadas en servidor, formularios `POST` y patrón `POST-Redirect-GET` (**sin API REST**).
- **Spring Security (`STATELESS`):** autenticación JWT `HS256` en cookie `HttpOnly; SameSite=Strict`, revocación inmediata por `token_version`, `BCryptPasswordEncoder`, protección CSRF por cookie (`CookieCsrfTokenRepository`) y control de acceso por roles (`ROLE_USUARIO` / `ROLE_ADMIN` con HTTP `403` en `/app/admin/**`).
- **PostgreSQL 15 Externo:** Spring JDBC (`HikariDataSource`) + driver `org.postgresql:postgresql` sobre 15 tablas relacionales externas. *(H2 existe únicamente en `<scope>test</scope>` en memoria para las pruebas JUnit 5, sin generar archivos en disco).*

---

## 2. Módulos e Historias Completadas (HU-01 a HU-20)

- **Portada Pública (`GET /`):** Landing Page *Scientific Immersion* con el ciclo científico de 6 etapas, garantías de ingeniería y acceso directo a `/auth/login` y `/auth/registro`.
- **Sprint 1 (`HU-01` a `HU-08`):** Login/Logout JWT + revocación por `token_version`, gestión de cuentas y roles (`ADMIN`), autorización en servidor `403` + aislamiento `user_id`, Biblioteca de Cafés (`CoffeeLot` + `RoastBatch`), cálculo dinámico de días desde tostión (`RoastAge`) y Equipos/Perfiles de Agua.
- **Sprint 2 (`HU-09` a `HU-14`):** Catálogo editable de 7 métodos base, Recetas con cálculo determinista `BrewRatio` (`1:x`), Pasos de vertido ordenados (`RecipeStep`) con avisos de coherencia no bloqueantes, Preparación guiada (*Brew Assistant*) con cronómetro JS por marcas temporales (`startedAt`, `pausedAt`, `accumulatedPauseMs`), instantánea prevista vs. real medido, correcciones auditables e Historial cronológico filtrable (`/app/historial`).
- **Sprint 3 (`HU-15` a `HU-20`):**
  - **HU-15 (`/app/catacion`):** Evaluaciones sensoriales descriptivas ligadas a preparaciones con preferencia afectiva separada (`PreferenceRecord`) y aviso explícito de que no sustituyen formularios oficiales SCA/CVA.
  - **HU-16 (`/app/catacion`):** Rueda concéntrica SVG original (`brewlab-v1.0`, 34 descriptores en 7 familias, sin copiar la rueda SCA/WCR) + buscador/lista accesible + descriptores personalizados.
  - **HU-17 (`/app/catacion`, `/app/analisis`, `/app/ficha`):** Gráficos SVG propios de perfil sensorial (radar + barras + tabla fuente, nunca dibujando `null` como `0`).
  - **HU-18 (`/app/analisis`):** Comparador lado a lado de sesiones de un mismo café con advertencias metodológicas (datos insuficientes, cafés/tuestes distintos, múltiples variables cambiadas simultáneamente, escalas incompatibles) e hipótesis orientativas deterministas.
  - **HU-19 (`/app/ficha`):** Ficha consolidada imprimible de café, tostiones, recetas, preparaciones y cataciones.
  - **HU-20 (`/app/admin/estado`):** Panel exclusivo `ADMIN` de estado funcional del sistema, verificación de las 15 tablas en PostgreSQL, conteos agregados (Ley 1581) y cuentas de prueba.

---

## 3. Cuentas de Demostración Académica `[DEMO]`

Al iniciar por primera vez sobre la base `brewlab_sprint3`, `Sprint3DemoSeeder` siembra automáticamente:

| Perfil | Correo | Contraseña | Contenido `[DEMO]` |
| :--- | :--- | :--- | :--- |
| **Usuario (Barista / Catador)** | `barista@brewlab.co` | `CafeEspecial2026!` | 2 cafés, 3 tostiones, 3 equipos, 1 agua, 2 recetas, 3 sesiones (2 del mismo café para comparar en HU-18) y 2 evaluaciones sensoriales con descriptores. |
| **Administrador** | `admin@brewlab.co` | `AdminBrew2026!` | Gestión de cuentas (`/app/admin/usuarios`) y Estado del sistema (`/app/admin/estado`). |

---

## 4. Compilar, Probar y Ejecutar

```powershell
cd "C:\xampp\tomcat\webapps\Proyecto BrewLab\brewlab-sprint3"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"

# 1. Ejecutar pruebas unitarias y de aceptación (HU-01..HU-20) y empaquetar JAR v1.0.0
.\mvnw.cmd test package

# 2. Iniciar BrewLab v1.0.0 conectado a PostgreSQL 15 externo (puerto 5434)
.\mvnw.cmd spring-boot:run
```

Luego abre `http://localhost:8080/` para ver la Landing Page o `http://localhost:8080/auth/login` para iniciar sesión.
