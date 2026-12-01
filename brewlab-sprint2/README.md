# BrewLab — Entregable Sprint 2 (Spring Boot · PostgreSQL Externo)

> **Alcance acumulado:** Este proyecto **Spring Boot 4.1.2 (`spring.io`)** integra **todo el Sprint 1 (`HU-01` a `HU-08`)** más las 6 historias del **Sprint 2 (`HU-09` a `HU-14`)** definidas en el Plan de Trabajo (26 puntos acumulados).  
> **Base de datos desacoplada:** La base de datos (`brewlab_sprint2`) se crea y administra **por aparte en PostgreSQL 15** (pgAdmin 4 o `psql`). Este proyecto **no contiene archivos `.db` embebidos ni scripts `.sql`**.

---

## 1. Pila Tecnológica (`spring.io` + Plan de Trabajo)

- **Spring Boot `4.1.2` / Java 21** con Tomcat embebido (`BrewLabSprint2Application`).
- **Spring MVC (`spring-boot-starter-webmvc`) + Thymeleaf:** páginas HTML5 renderizadas en servidor, formularios `POST` y redirecciones `POST-Redirect-GET` (sin API REST).
- **Spring Security (`STATELESS`):** autenticación JWT `HS256` en cookie `HttpOnly; SameSite=Strict`, revocación por `token_version`, `BCryptPasswordEncoder`, protección CSRF por cookie (`CookieCsrfTokenRepository`) y control de acceso por roles (`ROLE_USUARIO` / `ROLE_ADMIN`).
- **Persistencia SQL Externa:** Spring JDBC (`HikariDataSource`) + driver oficial **PostgreSQL** (`org.postgresql:postgresql`). *(H2 existe únicamente en `scope=test` en memoria para pruebas unitarias/integración sin archivos en disco).*

---

## 2. Funcionalidades Incluidas (HU-01 a HU-14)

### Sprint 1 (Conservado 100 %)
- **HU-01 y HU-02 (`/auth/login`, `/auth/registro`, `/auth/salir`):** Inicio y cierre de sesión con JWT en cookie `HttpOnly` y revocación vía `token_version`.
- **HU-03 y HU-04 (`/app/admin/usuarios`):** Gestión de cuentas de prueba/perfiles por `ADMIN`, bloqueo HTTP `403` a `USUARIO` y aislamiento por `user_id`.
- **HU-05, HU-06 y HU-08 (`/app/cafes`, `/app/cafes/lote`):** CRUD, búsqueda y archivado de `CoffeeLot` y `RoastBatch`, preservación de `NULL` (`—`) y cálculo dinámico de días desde tostión (`RoastAge`).
- **HU-07 (`/app/equipos`):** CRUD de molinos, métodos/drippers, equipos y perfiles de agua (`WaterProfile`).

### Sprint 2 (Nuevo)
- **HU-09 (`/app/recetas`):** Catálogo editable de 7 métodos base (V60, Kalita Wave, Chemex, AeroPress, Prensa Francesa, Origami, Clever Dripper) con parámetros orientativos, ratio calculado y creación en un clic.
- **HU-10 (`/app/recetas`, `/app/recetas/detalle`):** CRUD y duplicación de recetas vinculadas a café/tostión, equipo y agua, con cálculo determinista del ratio `1:x = agua ÷ dosis`.
- **HU-11 (`/app/recetas/detalle`):** Pasos de vertido ordenados (crear, editar, duplicar, reordenar `↑/↓`, eliminar) y avisos no bloqueantes de coherencia.
- **HU-12 (`/app/preparacion`):** Preparación guiada (*Brew Assistant*) con cronómetro JavaScript basado en marcas temporales (`startedAt`, `pausedAt`, `accumulatedPauseMs`), paso activo en vivo, pausa/reanudación, recuperación exacta al recargar y prevención de duplicados (`idempotency_key`).
- **HU-13 (`/app/preparacion`):** Instantánea inmutable de parámetros previstos separada de los valores reales medidos, observaciones y registro de correcciones auditables (`BrewEvent`).
- **HU-14 (`/app/historial`):** Historial cronológico de sesiones filtrable por café, método, estado y búsqueda textual.

---

## 3. Configuración de la Base de Datos Externa (PostgreSQL 15)

1. Crea la base de datos **`brewlab_sprint2`** y sus 11 tablas desde **pgAdmin 4** o **`psql`** (usando la guía externa entregada aparte).
2. Ajusta usuario/contraseña en `src/main/resources/application.properties` o mediante variables de entorno:
   ```properties
   brewlab.db.url=${BREWLAB_DB_URL:jdbc:postgresql://localhost:5434/brewlab_sprint2}
   brewlab.db.user=${BREWLAB_DB_USER:brewlab_user}
   brewlab.db.password=${BREWLAB_DB_PASSWORD:brewlab_pass}
   ```

---

## 4. Cuentas de Demostración Académica `[DEMO]`

Al arrancar por primera vez sobre las tablas vacías en PostgreSQL, `Sprint2DemoSeeder` siembra automáticamente (Ley 1581 de 2012):

| Perfil | Correo | Contraseña | Contenido `[DEMO]` |
| :--- | :--- | :--- | :--- |
| **Usuario (Barista / Catador)** | `barista@brewlab.co` | `CafeEspecial2026!` | 2 lotes de café, 3 tostiones, 3 equipos, 1 perfil de agua, 2 recetas con pasos y 2 sesiones históricas. |
| **Administrador** | `admin@brewlab.co` | `AdminBrew2026!` | Gestión de cuentas y perfiles en `/app/admin/usuarios`. |

---

## 5. Compilar, Probar y Ejecutar

```powershell
# Desde la carpeta brewlab-sprint2\
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"

# 1. Ejecutar pruebas unitarias y de aceptación (@SpringBootTest + MockMvc, HU-01..HU-14) y empaquetar JAR
.\mvnw.cmd test package

# 2. Iniciar la aplicación conectada a tu PostgreSQL 15 externo (http://localhost:8080)
.\mvnw.cmd spring-boot:run
```
