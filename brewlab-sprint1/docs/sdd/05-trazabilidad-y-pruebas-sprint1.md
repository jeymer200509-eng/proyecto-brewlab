# Fases 6 y 7 — Matriz de Trazabilidad, Evidencias y Actas del Sprint 1

## 1. Matriz de Trazabilidad del Sprint 1 (HU-01 a HU-08)

| HU | Requisito EARS / Regla | Implementación (Spring Boot) | Prueba Automatizada (`Sprint1SpringBootAcceptanceTest`) | Estado |
| :--- | :--- | :--- | :--- | :--- |
| **HU-01** | Inicio de sesión con correo/contraseña y emisión de JWT `HS256` en cookie `HttpOnly; SameSite=Strict`. | `AuthController`, `JwtService`, `SecurityConfig`, `templates/auth/login.html` | `hu01_hu02_login_cookie_httponly_csrf_and_logout_revocation` | Verificado |
| **HU-02** | Cierre de sesión con incremento de `token_version` en BD y expiración de cookie `brewlab_jwt`. | `AuthController.handleLogout`, `UserRepository.incrementTokenVersion`, `JwtCookieAuthenticationFilter` | `hu01_hu02_login_cookie_httponly_csrf_and_logout_revocation` | Verificado |
| **HU-03** | Creación de cuentas de prueba, asignación de perfil (`USUARIO`/`ADMIN`) y activación/desactivación por Administrador. | `AdminUsersController`, `UserRepository.setActive`, `UserRepository.updateRole`, `templates/admin/users.html` | `hu03_hu04_roles_admin_user_management_and_server_authorization` | Verificado |
| **HU-04** | Verificación en servidor de permisos por rol (`403` en `/app/admin/**` para `USUARIO`), CSRF y aislamiento por `user_id`. | `SecurityConfig`, `JwtCookieAuthenticationFilter`, `AdminUsersController`, repositorios | `hu03_hu04_roles_admin_user_management_and_server_authorization` | Verificado |
| **HU-05** | Registro de lote de café (`CoffeeLot`) con origen, variedad, proceso, validaciones y preservación de `NULL`. | `CoffeeLot`, `CoffeeValidators`, `CoffeeLotRepository`, `CoffeeLibraryController`, `templates/coffee/list.html` | `hu05_hu06_hu08_coffee_library_crud_isolation_null_integrity_and_roast_age` | Verificado |
| **HU-06** | Edición, listado, búsqueda, archivado y consulta de ficha de café propia. | `CoffeeLibraryController`, `CoffeeLotRepository`, `templates/coffee/list.html`, `templates/coffee/detail.html` | `hu05_hu06_hu08_coffee_library_crud_isolation_null_integrity_and_roast_age` | Verificado |
| **HU-07** | Registro, edición, listado y eliminación de molinos, métodos/drippers, otros equipos y perfiles de agua. | `Equipment`, `WaterProfile`, `EquipmentValidators`, `EquipmentRepository`, `WaterProfileRepository`, `EquipmentWaterController`, `templates/equipment/index.html` | `hu07_equipment_and_water_profiles_crud_and_isolation` | Verificado |
| **HU-08** | Cálculo dinámico de días calendario desde la fecha de tostión (`RoastAge`) y advertencia en fechas futuras. | `RoastAge`, `RoastBatch.ageAt`, `CoffeeLibraryController`, `templates/coffee/detail.html` | `hu05_hu06_hu08_coffee_library_crud_isolation_null_integrity_and_roast_age` | Verificado |

---

## 2. Acta Breve de Sprint 1 Review
- **Fecha:** 20 de noviembre de 2026 (corte Sprint 1)
- **Participantes:** Jeymer Gómez Vera (Developer / Scrum Master); revisión académica pendiente del docente Julián Barney Jaimes Rincón (Product Owner).
- **Incremento revisado:** Proyecto Spring Boot (`spring.io`) independiente `brewlab-sprint1` con Especificación v1.0, Spring MVC, Spring Security (`ROLE_USUARIO` / `ROLE_ADMIN`), autenticación JWT `HS256` en cookie `HttpOnly`, protección CSRF con Thymeleaf, Biblioteca de Cafés (`CoffeeLot` + `RoastBatch`), cálculo dinámico de días desde tostión (`RoastAge`) e inventario de Equipos y Perfiles de Agua, con datos `[DEMO]` sembrados al arrancar.
- **Resultado técnico:** Compilación, pruebas de integración con `MockMvc` (`@SpringBootTest`) y empaquetado JAR ejecutable aprobados mediante `.\mvnw.cmd test package`.

---

## 3. Acta Breve de Sprint 1 Retrospective
- **Qué salió bien:**
  - Adoptar la estructura oficial de Spring Boot (`spring-boot-starter-webmvc`, `spring-boot-starter-security`, `spring-boot-starter-thymeleaf`, `spring-boot-starter-jdbc`) alinea el código 100 % con la metodología declarada en el Plan de Trabajo y facilita el arranque en un comando sin configuración manual de Tomcat.
  - La combinación de Spring Security sin estado (`STATELESS`) con cookie `brewlab_jwt` `HttpOnly` + `token_version` en base de datos garantiza revocación inmediata al cerrar sesión o desactivar cuentas.
- **Qué mejorar para Sprint 2:**
  - Mantener la misma estructura de controladores `@Controller`, plantillas Thymeleaf y pruebas `@SpringBootTest` + `MockMvc` al implementar las historias HU-09 a HU-14.
