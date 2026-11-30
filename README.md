# Cinee Unified Platform (Java Desktop + Web Multiplataforma)

Proyecto unificado para **Curso Integrador I: Sistemas Software (UTP)** que integra en **un solo proyecto Maven y una única JVM** el sistema cliente de cine (`Cin_Integrado`), el panel administrador (`CineeAdmin`) y una nueva interfaz **Web Multiplataforma** con monitoreo y mantenimiento automatizado.

## ¿Por qué una sola JVM unificada?
Para **optimizar el consumo de memoria RAM** y evitar duplicar procesos:
- Un único proceso JVM comparte la configuración MySQL, el caché en memoria (**Google Guava**), las capas **DAO/Service** y el motor de monitoreo.
- Servidor Web embebido ligero (`com.sun.net.httpserver.HttpServer`) con consumo mínimo (~64–128 MB de Heap).

## Tecnologías y Librerías Integradas
- **Java 17 + Maven** (`pom.xml` unificado con `maven-shade-plugin` y `maven-javadoc-plugin`)
- **MySQL 8.0+** (`cinee_schema.sql`)
- **Google Guava**: Caché de cartelera y sesiones Web con TTL, `Preconditions`.
- **Apache POI**: Exportación de reportes gerenciales a Excel (`.xlsx`) desde Desktop y Web.
- **Apache Commons Lang**: Validación y sanitización de entradas.
- **Logback + SLF4J**: Logs estructurados por niveles (`INFO`, `WARN`, `ERROR`, `DEBUG`) con rotación diaria en `logs/`.
- **JUnit 5 + Mockito**: Pruebas unitarias y de seguridad.

## Cómo Compilar y Ejecutar
```bash
# 1. Compilar, ejecutar pruebas y generar JAR ejecutable
mvn clean package

# 2. Generar documentación Javadoc (en target/site/apidocs)
mvn javadoc:javadoc

# 3. Ejecutar en modo unificado (Launcher + Web + Monitoreo)
java -Xms64m -Xmx256m -jar target/cinee-unified-1.0.0.jar --mode=all
```

Modos disponibles:
- `--mode=all` : Abre el Launcher Desktop e inicia el servidor Web en `http://localhost:8080`.
- `--mode=web` : Inicia solo el servidor Web y API REST (ideal para servidor/despliegue).
- `--mode=client` : Abre directamente la Cartelera Desktop.
- `--mode=admin` : Abre directamente el Panel Administrador Desktop.

## Documentación del Proyecto Final (`docs/`)
- [01_ARQUITECTURA_Y_DISENO.md](docs/01_ARQUITECTURA_Y_DISENO.md) — Diagramas MVC, DAO, SOLID y uso de librerías.
- [02_INFORME_PRUEBAS_SOFTWARE_Y_SEGURIDAD.md](docs/02_INFORME_PRUEBAS_SOFTWARE_Y_SEGURIDAD.md) — Reporte de testing y seguridad OWASP.
- [03_PLAN_DESPLIEGUE_MONITOREO_MANTENIMIENTO.md](docs/03_PLAN_DESPLIEGUE_MONITOREO_MANTENIMIENTO.md) — Planes operativos, cron jobs y backups.
- [04_GUION_SUSTENTACION_PPT.md](docs/04_GUION_SUSTENTACION_PPT.md) — Guía para la exposición oral de 10 minutos.
