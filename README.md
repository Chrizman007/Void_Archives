# VOID ARCHIVES

[![CI/CD Pipeline - Void Archives](https://github.com/Chrizman007/Void_Archives/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/Chrizman007/Void_Archives/actions/workflows/ci-cd.yml)
![Cobertura Funcional](https://img.shields.io/badge/Cobertura_Funcional-100%25_(15%2F15_CU)-brightgreen)
![Análisis Estático](https://img.shields.io/badge/ESLint_%2B_Android_Lint-0_Errores-success)
![Versión](https://img.shields.io/github/v/tag/Chrizman007/Void_Archives?label=versi%C3%B3n&color=6f42c1)
![Docker Compose](https://img.shields.io/badge/Docker_Compose-Microservicios-2496ED?logo=docker&logoColor=white)
![AWS EC2](https://img.shields.io/badge/AWS_EC2-Producci%C3%B3n-FF9900?logo=amazonwebservices&logoColor=white)
![Android Nativo](https://img.shields.io/badge/Android-Java_SDK_37-3DDC84?logo=android&logoColor=white)

Sistema distribuido basado en microservicios (SOA) y cliente móvil nativo Android (Java) para la gestión, preservación multimedia y consulta del archivo de crónicas **Void Archives**.

> 📄 **Reporte de Evaluación:** Consulta la matriz verificable de pruebas automatizadas (`15/15 CU = 100%`), resultados de análisis estático y propiedades distribuidas en [`docs/Evidencias_Despliegue_Pruebas_y_Analisis_Estatico.md`](docs/Evidencias_Despliegue_Pruebas_y_Analisis_Estatico.md).

## Arquitectura del Proyecto

```text
Void_Archives/
├── .github/workflows/
│   └── ci-cd.yml                   # Pipeline automatizado CI/CD (GitHub Actions -> AWS EC2 & Releases APK)
├── backend_Void_Archives/          # Backend SOA / Microservicios + API Gateway
│   └── api/v1/
│       ├── nginx/                  # API Gateway (Nginx en puerto 3000)
│       ├── servicios/
│       │   ├── usuarios/           # Microservicio de Autenticación JWT y Gestión RBAC (Puerto 3002)
│       │   ├── articulos/          # Microservicio de Crónicas REST (3001), Multimedia Imágenes/Videos y gRPC (50051)
│       │   └── comentarios/        # Microservicio de Comentarios REST (Puerto 3004)
│       └── docker-compose.yml      # Orquestación de contenedores
└── FrontMobil/                     # Cliente Móvil Nativo Android (Java, XML, Retrofit 2, Glide, VideoView)
```

## Pipeline CI/CD (GitHub Actions + AWS EC2)

El repositorio cuenta con integración y despliegue continuo automatizado en [`.github/workflows/ci-cd.yml`](.github/workflows/ci-cd.yml):

```mermaid
flowchart LR
    PUSH["Push / Tag v* en main"] --> CIB["1. CI Backend SOA\nPruebas Node.js + Build Docker"]
    PUSH --> CIA["2. CI Android\nJUnit + Compilación VoidArchives.apk"]
    CIB --> CDAWS["3. CD AWS EC2\nDespliegue SSH + Docker Compose + Smoke Test HTTP"]
    CIA --> CDAWS
    CDAWS --> REL["4. GitHub Release\nPublicación SemVer con APK adjunto"]
```

1. **`CI • Backend Microservicios & Docker`**: Instala dependencias, ejecuta las suites de pruebas unitarias y de contratos (`node --test`) en `articulos` (incluyendo contrato gRPC `media.proto`), `usuarios` (RBAC y DTOs) y `comentarios`, y valida la construcción de las imágenes con `docker compose build`.
2. **`CI • Android App & Empaquetado APK`**: Configura JDK 25 y Android SDK, ejecuta pruebas unitarias JUnit (`./gradlew testDebugUnitTest`), compila el instalador `VoidArchives.apk` y lo almacena como artefacto descargable.
3. **`CD • Despliegue Continuo en AWS EC2`**: Tras aprobarse ambas fases de CI, se conecta vía SSH seguro (mediante *GitHub Encrypted Secrets*: `AWS_HOST`, `AWS_USER`, `AWS_SSH_KEY`) a la instancia EC2 en producción, sincroniza `main`, reconstruye los contenedores con `docker compose up -d --build` y ejecuta *Smoke Tests* contra `/health` y `/articulos`.
4. **`Release • Publicación Oficial SemVer`**: Al etiquetar una versión (`vX.Y.Z`), genera automáticamente el *GitHub Release* oficial adjuntando el archivo `VoidArchives.apk` listo para instalación directa.

## Historial de Versiones (SemVer)

- **`v1.0.0`**: Configuración base del Backend SOA, API Gateway Nginx y orquestación en Docker Compose.
- **`v1.1.0`**: Refactorización de los microservicios (`articulos`, `usuarios`, `comentarios`) en arquitectura limpia por capas (`dominio`, `infraestructura`, `negocios`) y transición a *Void Archives*.
- **`v1.2.0`**: Implementación del cliente móvil nativo en Android Studio (`FrontMobil`) con Java, Retrofit 2, Gson y Glide.
- **`v1.2.1`**: Integración de selector de imágenes desde la galería del dispositivo, filtrado de crónicas publicadas y respaldo automático de conexión USB/Wi-Fi.
- **`v1.3.0`**: Implementación de la vista de Administrador (*Cámara del Rey*) con indicadores KPI interactivos, buscador de inspección y archivado/restauración de crónicas.
- **`v1.4.0`**: Implementación de la consola de diagnóstico de red para Desarrollador (*Foco del Vacío*) y control de privilegios por rol (`lector`, `administrador`, `desarrollador`).
- **`v1.4.1`**: Ajuste de márgenes seguros (*Safe Area / WindowInsets*) para barra de estado, recorte de cámara y navegación en dispositivos con Android 15+.
- **`v1.5.0`**: Implementación del módulo de Gestión de Usuarios y Asignación de Roles (*RBAC - CU13*) en Backend y Cliente Móvil con protección de administrador raíz.
- **`v1.6.0`**: Integración de Gráfica Visual de Actividad por categoría (*CU09*), eliminación definitiva de crónicas (*CU04*), exportación de catálogo íntegro en `.JSON` (*CU15*) y diálogos de confirmación (*CU10*, *CU12*).
- **`v1.7.0`**: Soporte de archivos multimedia de video `.MP4` (*CU05*) con apartado de selección y carga en el editor de crónicas y reproductor integrado en la vista de detalle.
- **`v1.7.1`**: Actualización de dirección IP productiva en AWS EC2, optimización de *failover* automático de red e integración de iconografía oficial adaptativa.
- **`v1.8.0` / `v1.8.1`**: Implementación de pipeline automatizado CI/CD con GitHub Actions, despliegue continuo vía SSH a AWS EC2 con *Smoke Tests* y publicación automática de *Releases* con `VoidArchives.apk`.
- **`v1.9.0`**: Configuración de conexión modificable en caliente sin recompilación (`⚙ Servidor`), integración de análisis estático de código (**ESLint + Android Lint SARIF/HTML**) con remediación de hallazgos, cobertura funcional automatizada al **100 % (`15/15 CU`)** incluyendo streaming gRPC y concurrencia simultánea, y plantillas `.env.example` de portabilidad.
- **`v1.10.0`**: Estructuración explícita del cliente móvil Android en **3 capas (`Presentación`, `Negocio` y `Datos`)** e integración nativa del cliente **gRPC sobre HTTP/2 con Protocol Buffers (`:50051`)** para streaming binario de archivos multimedia y consola de verificación RPC en vivo.
