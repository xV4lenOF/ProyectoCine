# INFORME FINAL DE PROYECTO – CURSO INTEGRADOR I: SISTEMAS SOFTWARE

## CINEE UNIFIED PLATFORM – SISTEMA INTEGRADO DE GESTIÓN Y VENTA DE ENTRADAS MULTIPLATAFORMA ("LLAMA CINE / LLAMA PANEL")

---

## ÍNDICE DE CONTENIDOS

1. **Descripción General y Alcance del Proyecto Construido**
   - 1.1 Propósito y unificación en una sola JVM
   - 1.2 Alcance funcional implementado (Desktop + Web + Administración)
   - 1.3 Modos de ejecución del sistema (`--mode=all`, `web`, `client`, `admin`)
2. **Especificación de Requisitos y Reglas del Sistema Implementado**
   - 2.1 Requisitos funcionales implementados (RF)
   - 2.2 Requisitos no funcionales verificados (RNF)
   - 2.3 Reglas de negocio y validaciones (`ValidationService`)
   - 2.4 Matriz de trazabilidad requisitos–clases–pruebas
3. **Arquitectura de Software y Diseño Técnico**
   - 3.1 Arquitectura en capas MVC, DAO y Servicios
   - 3.2 Aplicación de principios SOLID en el proyecto
   - 3.3 Optimización de memoria RAM en JVM única (`-Xms64m -Xmx256m`)
   - 3.4 Librerías integradas mediante Apache Maven (`pom.xml`)
   - 3.5 Diseño lógico y físico de la base de datos MySQL (`cinee_db`)
4. **Construcción del Producto Final (Desktop, Web y Administración)**
   - 4.1 Lanzador unificado **LLAMA PANEL** (`CineeLauncher`)
   - 4.2 Cliente Desktop **LLAMA CINE** (`LlamaCinemaFrame`)
   - 4.3 Plataforma Web Embebida (`WebServer` :8080 y SPA frontend)
   - 4.4 Flujo transaccional de compra en 5 pasos y emisión de ticket PDF
   - 4.5 Panel Administrativo Desktop (`AdminFrame`) y Consola Web Admin
5. **Pruebas de Software y Seguridad (Avances 60% y 70%)**
   - 5.1 Conceptos y estrategia de Testing aplicada en el proyecto
   - 5.2 Pruebas unitarias automatizadas con JUnit 5 y Mockito (`11/11` exitosas)
   - 5.3 Pruebas funcionales integradas Desktop ↔ Web ↔ MySQL
   - 5.4 Pruebas de seguridad (OWASP) y controles implementados
   - 5.5 Observaciones levantadas durante los talleres de Testing y Seguridad
6. **Despliegue del Proyecto (Avance 80%)**
   - 6.1 Empaquetado con Apache Maven (`maven-shade-plugin` y `maven-javadoc-plugin`)
   - 6.2 Configuración de servidores: `HttpServer` embebido y MySQL 8.0.40
   - 6.3 Scripts de despliegue y ejecución automatizada
   - 6.4 Observaciones levantadas en el Taller de Despliegue
7. **Monitoreo y Observabilidad del Sistema (Avance 90%)**
   - 7.1 Mejores prácticas implementadas: Logs, Performance Tools y Health Tools
   - 7.2 Logs estructurados por niveles con SLF4J y Logback (`logback.xml`)
   - 7.3 Endpoints de salud (`/health`, `/metrics`), `MonitoringPanel` y `health_check.ps1`
   - 7.4 Plan Documentado de Monitoreo y umbrales operativos
8. **Mantenimiento, Continuidad Operativa y Respaldo (Avance 100%)**
   - 8.1 Mejores prácticas implementadas: Cron Jobs, Backups y Scripts
   - 8.2 Planificador interno `MaintenanceScheduler` y tareas en Task Scheduler
   - 8.3 Respaldos automatizados de MySQL (`backup_mysql.ps1` / `.bat`)
   - 8.4 Plan Documentado de Mantenimiento y Recuperación
9. **Anexos Técnicos**
   - Anexo A: Matriz de cumplimiento con la Rúbrica de Proyecto Final
   - Anexo B: Inventario completo de paquetes y clases (`pe.cinee.*` y `CLASES`)
   - Anexo C: Evidencia de compilación Maven y ejecución de pruebas
10. **Referencias Bibliográficas**

---

## 1. DESCRIPCIÓN GENERAL Y ALCANCE DEL PROYECTO CONSTRUIDO

### 1.1 Propósito y unificación en una sola JVM
**Cinee Unified Platform (LLAMA CINE / LLAMA PANEL)** es la solución informática final desarrollada para el curso **Curso Integrador I: Sistemas Software (UTP)**. El proyecto unifica en **un solo proyecto Maven (`pe.cinee:cinee-unified:1.0.0`)** y **una única Máquina Virtual de Java (JVM)** tres componentes que anteriormente operaban de forma aislada o no existían:
1. El sistema cliente de cine en escritorio (**Cin_Integrado**, rediseñado completamente en `LlamaCinemaFrame`).
2. El panel administrativo gerencial (**CineeAdmin**, ampliado en `pe.cinee.admin.*`).
3. Una nueva **Plataforma Web Multiplataforma** servida directamente desde la misma JVM mediante `com.sun.net.httpserver.HttpServer` en el puerto `8080`, junto con subsistemas integrados de **seguridad, pruebas automatizadas, monitoreo y mantenimiento**.

**¿Por qué una sola JVM unificada?**
Ejecutar cliente, administrador y servidor web en un único proceso JVM optimiza drásticamente el consumo de memoria RAM:
- Un solo proceso comparte la configuración de conexión a MySQL (`DatabaseConfig`), el caché en memoria de cartelera y sesiones (**Google Guava**), las capas **DAO/Service** y el motor de monitoreo (**MonitoringService**).
- El servidor HTTP embebido opera con un consumo típico de **28 MB a 128 MB de Heap**, bajo un límite configurado de `-Xms64m -Xmx256m`, evitando duplicar procesos `java.exe` en la estación de trabajo.

### 1.2 Alcance funcional implementado (Desktop + Web + Administración)
El producto final cubre de extremo a extremo la operación comercial y administrativa del cine:
- **Lanzador Unificado (`LLAMA PANEL`)**: Interfaz central para iniciar el Cliente Desktop, el Panel Admin Desktop, abrir la Plataforma Web en el navegador o configurar/probar la base de datos y su estado de salud.
- **Cliente Desktop (`LlamaCinemaFrame`) y Plataforma Web (`http://localhost:8080`)**:
  - Carrusel Hero rotativo en HD con fondo difuminado, etiqueta `EN CARTELERA HOY` y acceso directo a compra.
  - Pestaña **Cartelera** con tarjetas de películas, borde dorado de 2 px en *hover* y espaciado uniforme.
  - Pestaña **Próximamente** con insignia `PREVENTA`, **Fila Virtual** simulada y reserva anticipada.
  - Pestaña **Dulcería** con mascota **Llamita**, filtros por categoría (Combos, Canchita, Bebidas, Snacks) y cálculo de descuentos promocionales.
  - **Asistente de compra en 5 pasos**: 1) Horario con fechas reales, 2) Mapa de 60 butacas (6x10) sincronizado en tiempo real con MySQL, 3) Selección por tipo de boleto, 4) Dulcería y códigos promocionales, 5) Pago con validación estricta y generación de ticket PDF / comprobante.
- **Panel Administrativo Unificado (`AdminFrame` Desktop + Consola Web Admin oculta)**:
  - Autenticación segura contra la tabla `administradores` en MySQL.
  - **Dashboard KPI** con totales recaudados, tickets vendidos, distribución por método de pago y gráficos (`BarChartPanel`, `DonutChartPanel`).
  - **Gestión de Ventas**: Filtros por rango de fechas, búsqueda, ventana de detalle (`SaleDetailDialog`), anulación/eliminación de ventas y **exportación a Excel (`.xlsx`)** con Apache POI.
  - **Gestión de Catálogo (`CatalogAdminPanel`)**: CRUD completo de películas (Cartelera y Próximamente) con carga persistente de imágenes hacia `/uploads/`.
  - **Gestión de Dulcería, Tarifas y Descuentos (`SnacksPricingPanel`)**: CRUD de productos de confitería, precios por tipo de boleto y códigos promocionales.
  - **Monitoreo en Vivo (`MonitoringPanel`)**: Visualización de memoria Heap JVM, hilos activos, latencia MySQL y estado de endpoints `/health` y `/metrics`.

### 1.3 Modos de ejecución del sistema
El JAR unificado `target/cinee-unified-1.0.0.jar` admite cuatro modos de arranque mediante argumento CLI:

| Parámetro CLI | Comportamiento al Ejecutar | Uso Principal |
| :--- | :--- | :--- |
| `--mode=all` *(por defecto)* | Inicia el servidor Web en `:8080`, activa `MaintenanceScheduler` y abre el lanzador **LLAMA PANEL**. | Uso completo multiplataforma en estación local. |
| `--mode=web` | Inicia únicamente el servidor Web embebido, API REST (`/api/*`), endpoints `/health` y `/metrics` y cron de mantenimiento (sin GUI Swing). | Despliegue en modo servidor o segundo plano. |
| `--mode=client` | Abre directamente la ventana de Cartelera Desktop (**LLAMA CINE**). | Terminal de taquilla o punto de autoservicio. |
| `--mode=admin` | Abre directamente el login y **Panel Administrador Desktop**. | Estación de gerencia o administración. |

---

## 2. ESPECIFICACIÓN DE REQUISITOS Y REGLAS DEL SISTEMA IMPLEMENTADO

### 2.1 Requisitos funcionales implementados (RF)

| Código | Requisito Funcional | Implementación Concreta en el Proyecto |
| :--- | :--- | :--- |
| **RF-01** | Visualización de Cartelera y Próximamente | `CarteleraService` provee el catálogo con caché Guava hacia `LlamaCinemaFrame` (Desktop) y `WebServer` / `app.js` (Web). |
| **RF-02** | Control de disponibilidad de 60 butacas por función | `MySqlVentaDAO` consulta `venta_asientos` filtrando por película, fecha y horario para bloquear asientos ya vendidos en la matriz 6x10. |
| **RF-03** | Flujo de compra guiado en 5 pasos | Paso 1 Horario, Paso 2 Butacas, Paso 3 Boletos, Paso 4 Dulcería y Paso 5 Pago, implementados tanto en `LlamaCinemaFrame` como en `app.js`. |
| **RF-04** | Gestión de Dulcería, Tarifas y Descuentos | `SnacksPricingPanel` (Desktop) y módulo Admin Web permiten crear, editar y eliminar snacks, precios de entradas y cupones de descuento. |
| **RF-05** | Persistencia transaccional y emisión de comprobante | `VentaService` + `MySqlVentaDAO` ejecutan inserción atómica en `ventas`, `venta_detalles` y `venta_asientos` con commit/rollback; `TicketPDF` genera el comprobante. |
| **RF-06** | Autenticación segura de administradores | `LoginFrame` (Desktop) y modal Login Admin (Web) validan usuario y contraseña contra `administradores` usando `PasswordSecurity`. |
| **RF-07** | Dashboard gerencial, consulta y anulación de ventas | `DashboardPanel`, `SalesPanel`, `ReportsPanel` y `SaleDetailDialog` muestran KPIs, gráficos (`BarChartPanel`, `DonutChartPanel`), detalle y eliminación de ventas. |
| **RF-08** | Exportación de ventas a Excel `.xlsx` | `ExcelExportService` genera archivos `.xlsx` nativos con Apache POI desde Desktop (`SalesPanel`/`ReportsPanel`) y descarga directa desde Web (`/api/admin/export-excel`). |
| **RF-09** | CRUD de Películas con subida de pósters | `CatalogAdminPanel` y la Consola Web Admin permiten registrar/editar películas y subir imágenes persistentes en la ruta `/uploads/`. |
| **RF-10** | Monitoreo y Mantenimiento automatizado | `MonitoringService` expone `/health` y `/metrics`; `MaintenanceScheduler` ejecuta tareas periódicas cada 5 y 15 minutos; scripts respaldan `cinee_db`. |

### 2.2 Requisitos no funcionales verificados (RNF)

| Código | Categoría | Implementación Verificada |
| :--- | :--- | :--- |
| **RNF-01** | **Optimización de RAM** | JVM única ejecutada con `-Xms64m -Xmx256m`, manteniendo consumo base observado de ~28–45 MB en `CineeLauncher`. |
| **RNF-02** | **Seguridad de Datos y Acceso** | Hashing PBKDF2/SHA-256 con salt (`PasswordSecurity`), consultas `PreparedStatement` en todos los DAO/Repositorios y credenciales externas en `~/.cinee.properties`. |
| **RNF-03** | **Responsividad UI** | `ResponsiveScaler` adapta proporciones y fuentes en Swing según resolución de pantalla; el frontend Web usa CSS Grid/Flexbox responsivo. |
| **RNF-04** | **Observabilidad y Auditoría** | `logback.xml` registra eventos operativos en `logs/cinee-app.log` y eventos de seguridad en `logs/cinee-security.log` con rotación diaria. |
| **RNF-05** | **Portabilidad y Despliegue** | Empaquetado como Fat JAR auto-contenido (`cinee-unified-1.0.0.jar`) mediante Maven Shade sobre Java 17 y MySQL 8.0+. |

### 2.3 Reglas de negocio y validaciones (`ValidationService`)
Todas las compras y formularios pasan por `pe.cinee.service.ValidationService` (apoyado en `commons-lang3`):
- **Documento de identidad**: DNI debe tener exactamente 8 dígitos numéricos; RUC 11 dígitos numéricos; Carnet de Extranjería de 6 a 12 caracteres alfanuméricos.
- **Correo y teléfono**: Validación estricta mediante expresión regular de email y teléfono móvil peruano de 9 dígitos iniciado en `9`.
- **Sanitización contra inyección**: Se eliminan/neutralizan etiquetas HTML (`<`, `>`) para prevenir XSS y se bloquean/escapan prefijos peligrosos (`=`, `+`, `-`, `@`) para prevenir *Formula Injection* al exportar a Excel.
- **Coincidencia boletos–butacas**: En el paso 3 de compra, la suma de cantidades por tipo de boleto debe coincidir con la cantidad de butacas seleccionadas en el paso 2.

### 2.4 Matriz de trazabilidad requisitos–clases–pruebas

| Requisito | Clases / Módulos Involucrados | Prueba / Verificación |
| :--- | :--- | :--- |
| **RF-01 / RF-04** | `CarteleraService`, `CatalogAdminPanel`, `SnacksPricingPanel` | Carga en Desktop y Web + caché Guava |
| **RF-02 / RF-03 / RF-05** | `VentaService`, `MySqlVentaDAO`, `PersistenciaVentasMySQL`, `LlamaCinemaFrame`, `WebServer` | `VentaServiceTest` (2 casos Mockito) + prueba E2E MySQL |
| **RF-06 / RNF-02** | `PasswordSecurity`, `AdminRepository`, `LoginFrame` | `PasswordSecurityTest` (3 casos JUnit 5) |
| **RF-07 / RF-08** | `DashboardPanel`, `SalesPanel`, `ReportsPanel`, `ExcelExportService` | `ExcelExportServiceTest` (1 caso JUnit 5) + descarga Web |
| **RN (`ValidationService`)** | `ValidationService` | `ValidationServiceTest` (3 casos JUnit 5) |
| **RF-10 / RNF-04** | `MonitoringService`, `MonitoringPanel`, `MaintenanceScheduler` | `MonitoringServiceTest` (1 caso JUnit 5) + `/health` |
| **RNF-03** | `ResponsiveScaler` | `ResponsiveScalerTest` (1 caso JUnit 5) |

---

## 3. ARQUITECTURA DE SOFTWARE Y DISEÑO TÉCNICO

### 3.1 Arquitectura en capas MVC, DAO y Servicios
El sistema implementa una arquitectura limpia desacoplada en cuatro niveles dentro de la misma JVM:

```
+-----------------------------------------------------------------------------+
|                JVM ÚNICA OPTIMIZADA (-Xms64m -Xmx256m)                      |
+--------------------------------------+--------------------------------------+
|   PRESENTACIÓN DESKTOP (Java Swing)  |   PRESENTACIÓN WEB EMBEBIDA (:8080)  |
|  - CineeLauncher (LLAMA PANEL)       |  - WebServer (HttpServer nativo)     |
|  - LlamaCinemaFrame (Cliente)        |  - web/index.html, styles.css, app.js|
|  - AdminFrame (Dashboard, Sales,     |  - API REST (/api/*, /uploads/*)     |
|    Reports, Catalog, Snacks, Monit.) |  - Endpoints /health y /metrics      |
+------------------+-------------------+-------------------+------------------+
                   |                                       |
                   +-------------------+-------------------+
                                       v
+-----------------------------------------------------------------------------+
|                        CAPA DE SERVICIOS Y TRANSVERSALES                    |
|  VentaService | CarteleraService (Guava Cache) | ValidationService          |
|  ExcelExportService (Apache POI) | PasswordSecurity (PBKDF2/SHA-256)        |
|  MonitoringService | MaintenanceScheduler (Cron 5 min / 15 min)             |
+--------------------------------------+--------------------------------------+
                                       |
                                       v
+-----------------------------------------------------------------------------+
|                         CAPA DE ACCESO A DATOS (DAO)                        |
|  VentaDAO (Interfaz) <--- MySqlVentaDAO (PreparedStatement + Transacciones) |
|  SalesRepository | AdminRepository | Database | DatabaseConfig              |
+--------------------------------------+--------------------------------------+
                                       | JDBC (mysql-connector-j 9.1.0)
                                       v
+-----------------------------------------------------------------------------+
|                      BASE DE DATOS MYSQL 8.0+ (cinee_db)                    |
|  peliculas, salas, funciones, ventas, venta_detalles, venta_asientos,       |
|  administradores, clientes, auditoria                                       |
+-----------------------------------------------------------------------------+
```

### 3.2 Aplicación de principios SOLID en el proyecto
- **S (Responsabilidad Única)**: `ValidationService` solo valida y sanitiza entradas; `ExcelExportService` solo construye libros `.xlsx`; `MonitoringService` solo recopila salud/métricas; `MySqlVentaDAO` solo gestiona SQL de ventas.
- **O (Abierto/Cerrado)**: Al programar `VentaService` contra la interfaz `VentaDAO`, es posible agregar nuevas implementaciones de persistencia sin alterar las reglas de negocio.
- **L (Sustitución de Liskov)**: `MySqlVentaDAO` y los *mocks* usados en `VentaServiceTest` cumplen exactamente el contrato de `VentaDAO`.
- **I (Segregación de Interfaces)**: La lectura/escritura transaccional de ventas (`VentaDAO`) está separada de los repositorios de consulta gerencial (`SalesRepository`) y autenticación (`AdminRepository`).
- **D (Inversión de Dependencias)**: `VentaService` recibe `VentaDAO` por inyección en constructor, permitiendo pruebas unitarias aisladas con Mockito sin requerir conexión física a MySQL.

### 3.3 Optimización de memoria RAM en JVM única (`-Xms64m -Xmx256m`)
En lugar de levantar dos procesos JVM separados (uno para cliente y otro para admin) más un servidor externo de aplicaciones (como Tomcat o Spring Boot), `CineeLauncher` inicia los servicios compartidos una sola vez:
- `CarteleraService` mantiene la cartelera, dulcería y tarifas en un caché **Google Guava** compartido entre Desktop y Web.
- `HttpServer` reutiliza los mismos servicios en memoria sin duplicar objetos ni pools de conexión.
- En ejecución real verificada en **LLAMA PANEL**, el uso inicial de Heap se sitúa alrededor de **28 MB / 256 MB (10.9%)**.

### 3.4 Librerías integradas mediante Apache Maven (`pom.xml`)

| Artefacto Maven | Versión | Propósito en `Cinee Unified Platform` |
| :--- | :---: | :--- |
| `com.mysql:mysql-connector-j` | `9.1.0` | Conexión JDBC transaccional a MySQL 8.0+. |
| `com.google.guava:guava` | `33.3.1-jre` | Caché en memoria con TTL en `CarteleraService` y validaciones `Preconditions`. |
| `org.apache.poi:poi-ooxml` | `5.3.0` | Exportación de reportes de ventas a formato Excel `.xlsx`. |
| `org.apache.commons:commons-lang3` | `3.17.0` | Utilidades de validación y limpieza segura de cadenas en `ValidationService`. |
| `ch.qos.logback:logback-classic` + `slf4j-api` | `1.5.12` / `2.0.15` | Logging estructurado por niveles con rotación diaria en `logs/`. |
| `org.netbeans.external:AbsoluteLayout` | `RELEASE180` | Soporte de diseño Swing para componentes de compatibilidad. |
| `org.junit.jupiter:junit-jupiter` | `5.11.3` | Suite de pruebas unitarias (alcance `test`). |
| `org.mockito:mockito-core` + `mockito-junit-jupiter` | `5.14.2` | Simulación de `VentaDAO` en `VentaServiceTest`. |

### 3.5 Diseño lógico y físico de la base de datos MySQL (`cinee_db`)
El archivo `cinee_schema.sql` define las **9 tablas** relacionales del sistema en MySQL 8.0+:

| Tabla | Rol en el Sistema | Claves y Restricciones Principales |
| :--- | :--- | :--- |
| `peliculas` | Almacena películas en Cartelera y Próximamente | PK `id`, título, género, duración, clasificación, sinopsis, póster, estado |
| `salas` | Registra las salas del cine y su capacidad | PK `id`, nombre de sala, capacidad (60 asientos) |
| `funciones` | Vincula películas con salas y horarios | PK `id`, FK `pelicula_id -> peliculas(id)`, FK `sala_id -> salas(id)` |
| `ventas` | Encabezado de cada venta realizada en Desktop o Web | PK `id`, código único, cliente, documento, método pago, total, fecha |
| `venta_detalles` | Líneas de boletos y productos de dulcería vendidos | PK `id`, FK `venta_id -> ventas(id)` (`ON DELETE CASCADE`), cantidad, subtotal |
| `venta_asientos` | Registro de butacas ocupadas por película/horario | PK `id`, FK `venta_id -> ventas(id)`, código asiento (`A1`..`F10`) |
| `administradores` | Cuentas autorizadas para el Panel Admin | PK `id`, `usuario` UNIQUE, hash de contraseña + salt |
| `clientes` | Datos de clientes registrados en compras | PK `id`, `documento` UNIQUE, nombre, correo, teléfono |
| `auditoria` | Registro histórico de operaciones administrativas | PK `id`, usuario, acción, detalle, fecha |

---

## 4. CONSTRUCCIÓN DEL PRODUCTO FINAL (DESKTOP, WEB Y ADMINISTRACIÓN)

### 4.1 Lanzador unificado **LLAMA PANEL** (`CineeLauncher`)
`pe.cinee.app.CineeLauncher` actúa como orquestador principal cuando se ejecuta el sistema en modo `--mode=all`:
- Arranca el servidor web embebido (`WebServer`) en el puerto `8080` y el planificador `MaintenanceScheduler`.
- Presenta la ventana **LLAMA PANEL** con fondo oscuro (`#0B1120`), tipografía limpia sin emojis (eliminados para evitar renderizado de rectángulos `[]` en Windows) y cuatro botones principales:
  1. **Llama Cine (Desktop)**
  2. **Panel Admin (Desktop)**
  3. **Abrir Plataforma Web**
  4. **Configurar BD y Salud**
- Muestra en la barra inferior el monitoreo en vivo: `Heap RAM: XX MB / 256 MB`, `Web: http://localhost:8080` y `Cron Mantenimiento: ACTIVO`.

### 4.2 Cliente Desktop **LLAMA CINE** (`LlamaCinemaFrame`)
Se construyó una interfaz Swing moderna alineada visualmente con la versión Web:
- **Encabezado**: Identidad **LLAMA CINE & DULCERÍA**, navegación superior (`Cartelera`, `Próximamente`, `Dulcería`) y botón `Actualizar`.
- **Hero Carousel**: Muestra la película destacada con fondo difuminado del póster, insignia `EN CARTELERA HOY`, metadatos, sinopsis y botón `Comprar Entradas`.
- **Tarjetas de Películas (`RoundedCard` y `CoverPosterPanel`)**: Renderizado *cover* sin bordes blancos ni deformaciones, espaciado equilibrado entre póster y título, y **resaltado de borde dorado (`2 px`) al pasar el cursor (*hover*)**.
- **Próximamente y Dulcería**: Tarjetas con insignia `PREVENTA` / `Reservar Preventa` y tienda de confitería con categorías y promociones.

### 4.3 Plataforma Web Embebida (`WebServer` :8080 y SPA frontend)
`pe.cinee.web.WebServer` sirve los archivos estáticos (`src/main/resources/web/index.html`, `styles.css`, `app.js`) y expone la API REST JSON:
- **Frontend para clientes**: Carrusel hero animado, grilla de Cartelera, sección Próximamente con **Fila Virtual**, tienda de Dulcería con banner **Llamita** y asistente de compra en 5 pasos.
- **Consola Administrativa Web**: Accesible mediante modal de login oculto autenticado contra MySQL `administradores`, incluyendo KPIs, gráficos de barras, tabla de ventas con detalle y eliminación, exportación `.xlsx`, CRUD de Cartelera/Dulcería/Tarifas/Descuentos, carga persistente de pósters en `/uploads/` y pestaña de Monitoreo.

### 4.4 Flujo transaccional de compra en 5 pasos y emisión de ticket PDF
Tanto en Desktop como en Web, el usuario completa el mismo flujo validado:
1. **Horario**: Selección de fecha real y horario disponible.
2. **Butacas**: Grilla interactiva 6x10 (60 asientos) sincronizada en tiempo real con `venta_asientos` en MySQL.
3. **Boletos**: Elección de cantidades por tipo de entrada (General, Niño, Adulto Mayor, Estudiante).
4. **Dulcería**: Agregado de combos/snacks y aplicación de códigos de descuento.
5. **Pago**: Validación de datos del comprador (`ValidationService`), registro transaccional en MySQL (`MySqlVentaDAO`) y generación de comprobante PDF (`TicketPDF`).

### 4.5 Panel Administrativo Desktop (`AdminFrame`)
`pe.cinee.admin.ui.AdminFrame` integra seis módulos con paridad funcional respecto a la consola Web:
- `DashboardPanel`: Tarjetas KPI, gráfico de barras (`BarChartPanel`) y gráfico circular (`DonutChartPanel`).
- `SalesPanel` + `SaleDetailDialog`: Consulta filtrada de ventas, vista de detalle completo, anulación/eliminación y exportación Excel.
- `ReportsPanel`: Generación de resúmenes por rango de fechas (`DateRanges`) y exportación `.xlsx`.
- `CatalogAdminPanel`: Alta, edición y eliminación de películas en Cartelera y Próximamente con imagen.
- `SnacksPricingPanel`: Gestión de productos de dulcería, tarifas de boletos y descuentos.
- `MonitoringPanel`: Lectura en tiempo real de salud de BD, Heap JVM, hilos y logs recientes.

---

## 5. PRUEBAS DE SOFTWARE Y SEGURIDAD (AVANCES 60% Y 70%)

### 5.1 Conceptos y estrategia de Testing aplicada en el proyecto
Se aplicaron tres niveles de verificación sobre el código unificado:
1. **Pruebas Unitarias (JUnit 5 + Mockito)**: Evalúan de forma aislada la lógica de negocio, validaciones, criptografía, escalado y exportación Excel sin depender de MySQL físico.
2. **Pruebas de Integración**: Comprueban la persistencia real en `cinee_db` mediante `MySqlVentaDAO` y las respuestas JSON de `WebServer`.
3. **Pruebas Funcionales End-to-End**: Verifican los flujos completos entre Desktop, Web y MySQL.

### 5.2 Pruebas unitarias automatizadas con JUnit 5 y Mockito (`11/11` exitosas)
Ejecutadas automáticamente en cada compilación con `mvn clean package` (`maven-surefire-plugin:3.5.2`):

| Clase de Test | Casos | Comportamiento Verificado |
| :--- | :---: | :--- |
| `ResponsiveScalerTest` | 1 | Cálculo de factores de escala responsiva para Swing según tamaño de pantalla. |
| `MonitoringServiceTest` | 1 | Construcción del reporte de salud (`/health`) y métricas de Heap JVM. |
| `PasswordSecurityTest` | 3 | Generación de hash seguro con salt, validación exitosa de clave correcta y rechazo de clave errónea. |
| `ExcelExportServiceTest` | 1 | Generación física y estructura válida de libro `.xlsx` mediante Apache POI. |
| `ValidationServiceTest` | 3 | Validación de DNI/RUC/CE, correo/teléfono y neutralización de entradas con fórmulas/XSS. |
| `VentaServiceTest` | 2 | Persistencia exitosa usando `VentaDAO` simulado con Mockito y bloqueo de venta inválida antes de tocar BD. |

### 5.3 Pruebas funcionales integradas Desktop ↔ Web ↔ MySQL

| ID | Caso Funcional Probado | Resultado Observado | Estado |
| :--- | :--- | :--- | :---: |
| **PF-01** | Compra de entradas + dulcería desde `LlamaCinemaFrame` | Venta registrada en `ventas`, `venta_detalles` y `venta_asientos`; PDF generado. | Aprobado |
| **PF-02** | Sincronización de asientos entre Desktop y Web | Butaca comprada en Desktop aparece ocupada inmediatamente en `http://localhost:8080`. | Aprobado |
| **PF-03** | Validación estricta de formulario de pago | Rechaza DNI inválido, correo mal formado o teléfono distinto de 9 dígitos. | Aprobado |
| **PF-04** | CRUD de película + subida de imagen en Web Admin | Nueva película y su imagen en `/uploads/` visibles en Desktop y Web. | Aprobado |
| **PF-05** | Exportación a Excel desde Admin Desktop y Web | Archivo `.xlsx` generado correctamente con encabezados y montos numéricos. | Aprobado |

### 5.4 Pruebas de seguridad (OWASP) y controles implementados
Se aplicaron controles orientados a los principales riesgos **OWASP Top 10**:
- **Control de Acceso (A01)**: La conexión de aplicación usa el usuario MySQL `cinee_app` con permisos restringidos a `cinee_db` (sin privilegios de administración del servidor); el acceso administrativo exige autenticación contra `administradores`.
- **Criptografía (A02)**: `PasswordSecurity` almacena contraseñas mediante hash PBKDF2/SHA-256 con salt aleatorio; nunca se guardan contraseñas en texto plano ni números completos de tarjeta o CVV.
- **Prevención de Inyección (A03)**: Todas las consultas JDBC emplean `PreparedStatement` parametrizado; `ValidationService` sanitiza entradas contra XSS (`<script>`) e inyección de fórmulas Excel (`=`, `+`, `-`, `@`).
- **Trazabilidad de Seguridad**: Eventos de autenticación y anomalías se registran en `logs/cinee-security.log`.

### 5.5 Observaciones levantadas durante los talleres de Testing y Seguridad

| Observación Detectada | Corrección Implementada en el Código | Estado |
| :--- | :--- | :---: |
| Credenciales de conexión MySQL no debían residir en el código fuente. | Externalizadas a `C:\Users\<usuario>\.cinee.properties` mediante `DatabaseConfig` y `ConnectionDialog`. | Levantada |
| Posible inyección de fórmulas al exportar nombres de clientes a Excel. | Sanitización preventiva de prefijos `=`, `+`, `-`, `@` en `ValidationService` y `ExcelExportService`. | Levantada |
| Posible inyección HTML en vistas de la consola Web Admin. | Escape seguro de caracteres especiales tanto en backend Java como en `app.js`. | Levantada |
| Necesidad de probar lógica de ventas sin depender de MySQL levantado. | Desacoplamiento mediante interfaz `VentaDAO` + pruebas unitarias con Mockito (`VentaServiceTest`). | Levantada |

---

## 6. DESPLIEGUE DEL PROYECTO (AVANCE 80%)

### 6.1 Empaquetado con Apache Maven (`maven-shade-plugin` y `maven-javadoc-plugin`)
El archivo `pom.xml` unifica la compilación sobre **Java 17**:
- **`mvn clean package`**: Compila las clases Java, copia recursos web/configuración, ejecuta los 11 tests JUnit 5 y empaqueta con `maven-shade-plugin:3.6.0` el **Fat JAR ejecutable** `target/cinee-unified-1.0.0.jar` (`Main-Class: pe.cinee.app.CineeLauncher`).
- **`mvn javadoc:javadoc`**: Genera la documentación técnica HTML de todas las clases y métodos en `target/site/apidocs/`.

### 6.2 Configuración de servidores: `HttpServer` embebido y MySQL 8.0.40
- **Servidor Web Embebido (`pe.cinee.web.WebServer`)**: Utiliza `com.sun.net.httpserver.HttpServer` en el puerto `8080`, sirviendo la SPA frontend, API REST `/api/*`, archivos subidos en `/uploads/` y endpoints de monitoreo `/health` y `/metrics`.
- **Base de Datos MySQL 8.0.40**: Desplegada con el esquema `cinee_db` (`cinee_schema.sql`) y la cuenta de aplicación `cinee_app`.

### 6.3 Scripts de despliegue y ejecución automatizada

| Archivo / Comando | Función en el Despliegue |
| :--- | :--- |
| `scripts/build_and_run.bat` | Ejecuta `mvn clean package` y arranca el JAR unificado si todas las pruebas pasan. |
| `INICIAR_CINEE.bat` | Inicia MySQL portátil 8.0.40 si está detenido y lanza la aplicación con `-Xms64m -Xmx256m --mode=all`. |
| `java -Xms64m -Xmx256m -jar target/cinee-unified-1.0.0.jar --mode=web` | Comando de despliegue ligero en modo solo servidor Web + API + Monitoreo. |

### 6.4 Observaciones levantadas en el Taller de Despliegue
- **Arranque automático de MySQL**: Se automatizó la verificación e inicio del servicio `mysqld` dentro de `INICIAR_CINEE.bat` para evitar fallos de conexión en equipos recién encendidos.
- **Compatibilidad visual en Windows**: Se eliminaron caracteres Unicode emoji de los botones de `CineeLauncher` (**LLAMA PANEL**) para evitar rectángulos `[]` en fuentes Swing de Windows.
- **Persistencia de imágenes subidas**: `WebServer` guarda pósters subidos desde Admin en una carpeta `/uploads/` persistente accesible tanto por Web como por Desktop.

---

## 7. MONITOREO Y OBSERVABILIDAD DEL SISTEMA (AVANCE 90%)

### 7.1 Mejores prácticas implementadas: Logs, Performance Tools y Health Tools
El proyecto cubre los tres ejes recomendados para observabilidad:
1. **Logs estructurados**: Bitácora clasificada por severidad (`INFO`, `WARN`, `ERROR`, `DEBUG`) y separada por dominio (aplicación vs. seguridad).
2. **Performance Tools**: Medición en vivo de memoria Heap JVM (`used`, `max`, `%`), conteo de hilos activos y tráfico HTTP atendido.
3. **Health Tools**: Verificación activa de conectividad MySQL (`SELECT 1`) y disponibilidad del servidor embebido.

### 7.2 Logs estructurados por niveles con SLF4J y Logback (`logback.xml`)
Configurados en `src/main/resources/logback.xml`:
- **`STDOUT`**: Salida en consola para diagnóstico inmediato.
- **`logs/cinee-app.log`**: Registro operativo general con política de rotación diaria (`TimeBasedRollingPolicy`).
- **`logs/cinee-security.log`**: Registro exclusivo de intentos de login administrativo, accesos denegados y eventos de validación sospechosos.

### 7.3 Endpoints de salud (`/health`, `/metrics`), `MonitoringPanel` y `health_check.ps1`
- **`GET http://localhost:8080/health`**: Retorna JSON con estado global (`UP` / `DEGRADED`), estado de MySQL (`dbStatus`), latencia de respuesta y tiempo activo (`uptimeSeconds`).
- **`GET http://localhost:8080/metrics`**: Retorna métricas JSON de Heap JVM usado/máximo, hilos activos y peticiones procesadas.
- **`MonitoringPanel` (Desktop) y pestaña Monitoreo (Web Admin)**: Permiten inspeccionar gráficamente estas métricas desde la interfaz gráfica.
- **`scripts/health_check.ps1`**: Script PowerShell para consultar `/health` y `/metrics` desde línea de comandos o tareas automatizadas.

### 7.4 Plan Documentado de Monitoreo y umbrales operativos

| Indicador (KPI Técnico) | Fuente | Rango Saludable | Umbral Crítico / Acción |
| :--- | :--- | :--- | :--- |
| **Memoria Heap JVM** | `/metrics` / `LLAMA PANEL` | `< 75%` (< 192 MB) | `>= 85%`: Revisar `cinee-app.log` y reiniciar servicio fuera de horario pico. |
| **Conectividad MySQL (`SELECT 1`)** | `/health` | `UP` (< 50 ms) | `DOWN` o `> 500 ms`: Verificar `mysqld.exe` y ejecutar `INICIAR_CINEE.bat`. |
| **Disponibilidad Web (:8080)** | `health_check.ps1` | `HTTP 200 OK` | Timeout / `5xx`: Revisar puerto `8080` y reiniciar JVM unificada. |
| **Fallos de Autenticación Admin** | `logs/cinee-security.log` | `0 – 2 / hora` | `>= 5` seguidos: Auditar IP/usuario y rotar contraseña en `administradores`. |

---

## 8. MANTENIMIENTO, CONTINUIDAD OPERATIVA Y RESPALDO (AVANCE 100%)

### 8.1 Mejores prácticas implementadas: Cron Jobs, Backups y Scripts
Para garantizar continuidad operativa sin intervención manual, el sistema combina programación interna dentro de la JVM con tareas programadas del sistema operativo Windows.

### 8.2 Planificador interno `MaintenanceScheduler` y tareas en Task Scheduler
- **Cron Interno (`pe.cinee.maintenance.MaintenanceScheduler`)**: Se inicia automáticamente con la plataforma y ejecuta:
  - **Cada 5 minutos**: Verificación automática de salud de BD y memoria Heap JVM, registrando el estado en `logs/cinee-app.log`.
  - **Cada 15 minutos**: Limpieza automática de sesiones web expiradas y mantenimiento de estructuras en caché.
- **Cron del Sistema Operativo (`scripts/register_cron_windows.ps1`)**: Registra una tarea programada en **Windows Task Scheduler** para ejecutar diariamente el respaldo automático de MySQL.

### 8.3 Respaldos automatizados de MySQL (`backup_mysql.ps1` / `.bat`)
Los scripts `scripts/backup_mysql.ps1` y `scripts/backup_mysql.bat`:
- Ejecutan `mysqldump` sobre la base `cinee_db` usando las credenciales locales configuradas.
- Generan archivos de respaldo con marca de tiempo (`backups/cinee_db_YYYYMMDD_HHMMSS.sql`) listos para restauración rápida.

### 8.4 Plan Documentado de Mantenimiento y Recuperación

| Actividad | Frecuencia | Mecanismo / Script | Procedimiento de Ejecución / Recuperación |
| :--- | :--- | :--- | :--- |
| **Chequeo de salud y limpieza de sesiones** | Cada 5 y 15 min | `MaintenanceScheduler` (JVM) | Automático en segundo plano; auditable en `logs/cinee-app.log`. |
| **Backup completo de `cinee_db`** | Diario (programado) | `backup_mysql.ps1` + `register_cron_windows.ps1` | Exporta estructura + datos a `backups/` verificando integridad del `.sql`. |
| **Rotación de archivos de log** | Diaria | `logback.xml` | Archiva logs diarios evitando saturación de disco. |
| **Restauración ante fallo crítico** | Bajo incidente | Administrador + MySQL CLI | Restaurar último respaldo (`mysql cinee_db < backup.sql`) y relanzar `INICIAR_CINEE.bat`. |

---

## 9. ANEXOS TÉCNICOS

### Anexo A: Matriz de cumplimiento con la Rúbrica de Proyecto Final

| Criterio de Evaluación (Puntaje) | Cumplimiento Verificado en el Proyecto |
| :--- | :--- |
| **Pruebas de Software y Seguridad (2 pts)** | 11 pruebas automatizadas JUnit 5 + Mockito (`100%` passing), pruebas funcionales Desktop/Web/MySQL, controles OWASP (`PasswordSecurity`, `PreparedStatement`, `ValidationService`) y observaciones levantadas (Sección 5). |
| **Despliegue del Proyecto (2 pts)** | Proyecto Maven unificado (`pom.xml`), Fat JAR `cinee-unified-1.0.0.jar`, `mvn javadoc:javadoc`, `WebServer` (:8080), MySQL 8.0.40 (`cinee_db`) y scripts `INICIAR_CINEE.bat` / `build_and_run.bat` (Sección 6). |
| **Monitoreo del Proyecto (5 pts)** | Logs estructurados Logback (`cinee-app.log` y `cinee-security.log`), `MonitoringService` (`/health`, `/metrics`), `MonitoringPanel` Desktop/Web, `health_check.ps1` y Plan de Monitoreo (Sección 7). |
| **Mantenimiento del Proyecto (5 pts)** | `MaintenanceScheduler` (cron 5 y 15 min), `backup_mysql.ps1`/`.bat`, `register_cron_windows.ps1` y Plan de Mantenimiento y Recuperación (Sección 8). |
| **Construcción del Producto Final (4 pts)** | Solución completa (Desktop + Web + Admin + BD) en JVM única, código alineado a documentación, MVC/DAO/SOLID, Guava/POI/Commons/Logback (Secciones 3 y 4). |
| **Sustentación Oral (2 pts)** | Guion estructurado para exposición grupal de 10 minutos en `docs/04_GUION_SUSTENTACION_PPT.docx`. |

### Anexo B: Inventario completo de paquetes y clases (`pe.cinee.*` y `CLASES`)

| Paquete | Clases | Responsabilidad |
| :--- | :--- | :--- |
| `pe.cinee.app` | `CineeLauncher`, `ResponsiveScaler` | Arranque CLI (`--mode=all/web/client/admin`), ventana **LLAMA PANEL** y escalado UI. |
| `pe.cinee.desktop` | `LlamaCinemaFrame` | Cliente Desktop Swing: Hero Carousel, Cartelera, Próximamente, Dulcería y compra en 5 pasos. |
| `pe.cinee.web` | `WebServer` | Servidor HTTP (:8080), API REST (`/api/*`), carga de pósters `/uploads/` y frontend SPA. |
| `pe.cinee.admin` | `App`, `Database`, `DatabaseConfig`, `AdminRepository`, `PasswordSecurity` | Núcleo de configuración MySQL, conexión JDBC, login seguro y utilidades admin. |
| `pe.cinee.admin.model` | `DashboardData`, `DetailLine`, `SaleDetail`, `SaleRecord` | Modelos de datos para reportes, KPIs y detalle de ventas. |
| `pe.cinee.admin.repository` | `SalesRepository` | Consultas SQL parametrizadas de ventas, agregaciones y filtros gerenciales. |
| `pe.cinee.admin.ui` | `AdminFrame`, `LoginFrame`, `ConnectionDialog`, `DashboardPanel`, `SalesPanel`, `ReportsPanel`, `CatalogAdminPanel`, `SnacksPricingPanel`, `MonitoringPanel`, `SaleDetailDialog`, `BarChartPanel`, `DonutChartPanel`, `DateRanges`, `Ui` | Interfaz gráfica completa del Panel Administrativo Desktop. |
| `pe.cinee.dao` | `VentaDAO`, `MySqlVentaDAO` | Interfaz DAO e implementación transaccional MySQL para ventas, detalles y asientos. |
| `pe.cinee.service` | `VentaService`, `CarteleraService`, `ValidationService`, `ExcelExportService` | Reglas de negocio, caché Guava, validaciones de seguridad y exportación `.xlsx`. |
| `pe.cinee.monitoring` | `MonitoringService` | Salud de BD (`SELECT 1`), métricas JVM y payloads `/health` y `/metrics`. |
| `pe.cinee.maintenance` | `MaintenanceScheduler` | Cron interno cada 5 min (salud) y 15 min (limpieza de sesiones). |
| `CLASES` | `PersistenciaVentasMySQL`, `TicketPDF`, clases de soporte | Adaptador hacia `MySqlVentaDAO` y generación de comprobantes PDF. |

### Anexo C: Evidencia de compilación Maven y ejecución de pruebas
Salida verificada de `mvn clean package` sobre la versión final del proyecto:
```text
[INFO] Compiling 74 source files with javac [debug release 17] to target\classes
[INFO] Compiling 6 source files with javac [debug release 17] to target\test-classes
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running pe.cinee.app.ResponsiveScalerTest       -> Tests run: 1, Failures: 0, Errors: 0
[INFO] Running pe.cinee.monitoring.MonitoringServiceTest -> Tests run: 1, Failures: 0, Errors: 0
[INFO] Running pe.cinee.security.PasswordSecurityTest   -> Tests run: 3, Failures: 0, Errors: 0
[INFO] Running pe.cinee.service.ExcelExportServiceTest  -> Tests run: 1, Failures: 0, Errors: 0
[INFO] Running pe.cinee.service.ValidationServiceTest   -> Tests run: 3, Failures: 0, Errors: 0
[INFO] Running pe.cinee.service.VentaServiceTest        -> Tests run: 2, Failures: 0, Errors: 0
[INFO] Results:
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Replacing F:\Proyectos\ProyectoCine\target\cinee-unified-1.0.0.jar with shaded jar.
[INFO] BUILD SUCCESS
```

---

## 10. REFERENCIAS BIBLIOGRÁFICAS

- Apache Maven Project. (2025). *Apache Maven Shade Plugin & Javadoc Plugin*. https://maven.apache.org/plugins/
- Apache POI. (2025). *Apache POI – Java API for Microsoft Documents*. https://poi.apache.org/
- Google. (2025). *Guava: Google Core Libraries for Java*. https://github.com/google/guava
- JUnit Team. (2025). *JUnit 5 User Guide*. https://junit.org/junit5/docs/current/user-guide/
- Mockito. (2025). *Mockito Framework Documentation*. https://site.mockito.org/
- Oracle. (2025). *MySQL 8.0 Reference Manual & Connector/J Guide*. https://dev.mysql.com/doc/
- OWASP Foundation. (2025). *OWASP Top 10: Web Application Security Risks*. https://owasp.org/www-project-top-ten/
- QOS.ch. (2025). *Logback & SLF4J Manual*. https://logback.qos.ch/manual/
- Universidad Tecnológica del Perú (UTP). (2026). *Consigna y Rúbrica para el Proyecto Final – Curso Integrador I: Sistemas Software*.
