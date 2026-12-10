# Evidencias de Pruebas Automatizadas (100 % Cobertura Funcional), Análisis Estático y Arquitectura

## 1. Cobertura Funcional Verificable (`15 / 15 = 100.0 %`)

> **Fórmula de Evaluación:** `Cobertura Funcional = Funcionalidades Probadas / Total de Funcionalidades`
> - **Total de funcionalidades del sistema:** `15` Casos de Uso (`CU01` a `CU15`)
> - **Funcionalidades con pruebas automatizadas ejecutables en CI/CD:** `15` Casos de Uso
> - **Cobertura Funcional Obtenida:** **`15 / 15 = 100.0 %`** *(Requisito mínimo: `>= 70 %`)*

| ID | Caso de Uso | Suite Automatizada Ejecutable | Protocolo / Verificación | Estado |
| :--- | :--- | :--- | :--- | :---: |
| **CU01** | Iniciar Sesión | [`funcional_usuarios.test.js`](../backend_Void_Archives/api/v1/servicios/usuarios/tests/funcional_usuarios.test.js) | REST `POST /auth/login` + Bcrypt + Header `Bearer JWT` + `401` | ✅ |
| **CU02** | Registrar Artículo | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | REST `POST /articulos` + Protección RBAC Admin (`201` / `403`) | ✅ |
| **CU03** | Actualizar Artículo | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | REST `PUT /articulos/:id` + Validación de esquema | ✅ |
| **CU04** | Eliminar Artículo | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | REST `DELETE /articulos/:id` + Confirmación `404` | ✅ |
| **CU05** | Subir Archivo Multimedia | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | REST Imagen PNG + REST Video `.MP4` + **Streaming Binario gRPC** | ✅ |
| **CU06** | Consumir API Pública | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | Consulta JSON + Simulación Rupturas `FA01` (`400`) y `FA02` (`404`) | ✅ |
| **CU07** | Registrar Cuenta Nueva | [`funcional_usuarios.test.js`](../backend_Void_Archives/api/v1/servicios/usuarios/tests/funcional_usuarios.test.js) | REST `POST /auth/registro` + Rol `lector` + Duplicado (`400`) | ✅ |
| **CU08** | Buscar y Visualizar Artículos | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | **8 Lecturas Concurrentes (`Promise.all`)** + Cooldown de Vistas | ✅ |
| **CU09** | Consultar Actividad | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | KPIs y distribución sobre las 5 categorías oficiales | ✅ |
| **CU10** | Cerrar Sesión | [`funcional_usuarios.test.js`](../backend_Void_Archives/api/v1/servicios/usuarios/tests/funcional_usuarios.test.js) | Bloqueo `401` inmediato en endpoints protegidos sin sesión JWT | ✅ |
| **CU11** | Publicar Comentario | [`funcional_comentarios.test.js`](../backend_Void_Archives/api/v1/servicios/comentarios/tests/funcional_comentarios.test.js) | **10 Peticiones Simultáneas (`Promise.all`)** con orden exacto `1..10` | ✅ |
| **CU12** | Moderar Comentario | [`funcional_comentarios.test.js`](../backend_Void_Archives/api/v1/servicios/comentarios/tests/funcional_comentarios.test.js) | REST `DELETE /comentarios/:id` (`403` Lector / `200` Admin) | ✅ |
| **CU13** | Asignar Rol a Usuario | [`funcional_usuarios.test.js`](../backend_Void_Archives/api/v1/servicios/usuarios/tests/funcional_usuarios.test.js) | RBAC `PUT /auth/usuarios/:id/rol` + Inmutabilidad Admin Raíz (`403`) | ✅ |
| **CU14** | Archivar Artículo | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | Transición `Publicado` ➔ `Archivado` ➔ `Publicado` | ✅ |
| **CU15** | Exportar Catálogo JSON | [`funcional_articulos.test.js`](../backend_Void_Archives/api/v1/servicios/articulos/tests/funcional_articulos.test.js) | Serialización JSON íntegra de respaldo con metadatos multimedia | ✅ |
| **CFG** | Conexión sin Recompilar | [`ExampleUnitTest.java`](../FrontMobil/app/src/test/java/com/voidarchives/ExampleUnitTest.java) | JUnit 4: Cambio en caliente de IP/Puerto y rutas multimedia | ✅ |

---

## 2. Resultados e Interpretación del Análisis Estático de Código

El pipeline CI/CD ejecuta automáticamente análisis estático en cada `push` y publica los artefactos `Reportes-Analisis-Estatico-ESLint` (JSON) y `Reporte-Analisis-Estatico-Android-Lint` (HTML + SARIF):

| Componente | Herramienta | Hallazgos Detectados (Antes) | Atención y Corrección Aplicada | Estado Actual (Después) |
| :--- | :--- | :--- | :--- | :--- |
| **Backend SOA** (`articulos`, `usuarios`, `comentarios`) | **ESLint v9** (`npm run lint`) | **7 errores** (`no-unused-vars`) en `ArticuloRepositorio.js` y `Guard.js`. | Estandarización de parámetros de excepción controlada (`_error`) y reglas estrictas `no-undef`, `no-eval`, `no-var`. | **`0 errores, 0 advertencias`** |
| **Cliente Móvil Android** (`FrontMobil`) | **Android Lint** (`./gradlew lintDebug`) | **33 advertencias** `DefaultLocale` y **5 advertencias** `UnusedResources` (`0 errores`). | Parametrización explícita con `Locale.ROOT` en 10 clases Java, elevación de `DefaultLocale` a severidad `error` en [`lint.xml`](../FrontMobil/app/lint.xml) y depuración de recursos XML sin uso. | **`0 errores, 0 DefaultLocale, 0 UnusedResources`** |

---

## 3. Transparencias, Concurrencia y Estrategia de Recuperación

- **Transparencia de Acceso y Heterogeneidad:** Coexistencia de REST/JSON (vía Nginx `:3000`) y Streaming Binario gRPC/Protobuf (`:50051` con `media.proto`).
- **Transparencia de Ubicación y Reubicación (Sin Recompilación):** El botón **`⚙ Servidor`** en el cliente Android permite modificar IP/Dominio y Puerto en caliente (`SharedPreferences` + `ServerConfigHelper`) con prueba `/health` integrada.
- **Concurrencia y Consistencia:** Transacciones ACID en MongoDB (`session.startTransaction()`) + secuencia atómica `$inc` sobre `CommentCounter` en comentarios y `$inc` con cooldown anti-spam en vistas de artículos.
- **Operación, Seguridad y Recuperación:** Secretos SSH cifrados en *GitHub Encrypted Secrets*, variables `.env` externas (con plantillas `.env.example`), memoria Swap de 2 GB en AWS EC2, *Smoke Tests* automáticos post-despliegue y nodo de contingencia local en Docker nativo (WSL2).
