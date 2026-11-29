# VOID ARCHIVES

Sistema distribuido basado en microservicios y cliente móvil nativo Android (Java) para la gestión y consulta del archivo de crónicas **Void Archives**.

## Arquitectura del Proyecto

```text
Void_Archives/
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
