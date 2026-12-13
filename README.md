<div align="center">

# 🎼 My Favourite Composer

**Aplicación web de catálogo de compositores y obras musicales con Spring Boot**

[![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Thymeleaf](https://img.shields.io/badge/Thymeleaf-3-005F0F?logo=thymeleaf&logoColor=white)](https://www.thymeleaf.org/)
[![Bootstrap](https://img.shields.io/badge/Bootstrap-5.3-7952B3?logo=bootstrap&logoColor=white)](https://getbootstrap.com/)
[![Lombok](https://img.shields.io/badge/Lombok-✓-BC4521)](https://projectlombok.org/)
[![Maven](https://img.shields.io/badge/Maven-3.9-C71A36?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![Docker](https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white)](#-docker)
[![Tests](https://img.shields.io/badge/tests-20%20passing-brightgreen)](#-tests)

Proyecto de **Desarrollo Web en Entorno Servidor** · 2º DAW · IES Mutxamel

[Funcionalidades](#-funcionalidades) · [Capturas](#-capturas) · [Arquitectura](#-arquitectura) · [Puesta en marcha](#-puesta-en-marcha) · [Versiones](#-versiones) · [Memoria](docs/memoria/memoria-v2.9-unidad5.pdf)

</div>

---

## 📖 Descripción

*My Favourite Composer* es una aplicación web para gestionar un catálogo de compositores y sus obras: altas, ediciones y borrados, búsquedas y filtros, imágenes, suscripciones por correo y una interfaz en **castellano y valenciano**.

El proyecto crece con cada unidad del curso. Cada versión queda marcada con una etiqueta de Git, así que todas siguen accesibles (ver [Versiones](#-versiones)).

## ✨ Funcionalidades

| Área | Qué incluye |
|------|-------------|
| **Modelo de dominio** | Entidades con Lombok (`Composer`, `MusicalPiece`, `Subscriber`) separadas de los DTOs de los formularios, que son *records* |
| **Repositorios** | Repositorios en memoria con CRUD completo. Un `CommandLineRunner` carga los CSV al arrancar y cada cambio se guarda en el CSV |
| **CRUD y URIs** | URIs REST-like con `@PathVariable` (`/composer/{stageName}`, `/pieces/{id}/edit`...) y el patrón POST-redirect-GET |
| **Filtros** | Filtros de texto (nombre y título) y por elemento de lista (nacionalidad e instrumentación) |
| **Validación** | Bean Validation en los DTOs, reglas de negocio en los servicios (p. ej. una obra no se puede estrenar antes de que naciera su compositor) |
| **Gestión de errores** | `@ControllerAdvice` con excepciones propias y códigos HTTP adecuados |
| **Atributos ocultos** | Las tres alternativas: asignación en el servicio, campo `hidden` y DTO ad-hoc |
| **Configuración** | `email.properties`, mensajes y `version.properties` leídos con clases `@Configuration` |
| **i18n (ES / VA)** | Toda la interfaz en castellano y valenciano (`MessageSource` + `SessionLocaleResolver`). Cada compositor y obra guarda el idioma en el que se añadió, y la biografía se guarda por idioma |
| **Ficheros y correo** | Subida de imágenes y suscripciones con aviso por correo asíncrono (`@Async` + `JavaMailSender`) |
| **Logs** | SLF4J: info en controladores y servicios, warnings de negocio y errores en las excepciones |

## 📸 Capturas

| Catálogo con filtros | Ficha del compositor |
|:---:|:---:|
| ![Lista de compositores](docs/img/lista-compositores.png) | ![Ficha del compositor](docs/img/ficha-compositor.png) |
| **Filtro por instrumentación** | **Validaciones del formulario** |
| ![Filtro por instrumentación](docs/img/filtro-instrumentacion.png) | ![Validaciones](docs/img/validaciones.png) |
| **Versión en valenciano** | **Etiqueta del idioma de alta** |
| ![Lista en valenciano](docs/img/lista-valenciano.png) | ![Compositor añadido en valenciano](docs/img/compositor-valenciano.png) |

## 🏗 Arquitectura

```
Navegador ──► Controladores (Spring MVC) ──► Servicios ──► Repositorios en memoria ──► CSV
                 │  DTOs (records)             │ reglas de negocio      │ carga: CommandLineRunner
                 ▼                             ▼ logs (SLF4J)           ▼ guardado tras cada cambio
           Vistas Thymeleaf + Bootstrap   MessageSource (ES / VA)
```

```
src/main/java/com/example/controllers
├── ControllersApplication.java   main + CommandLineRunner
├── config/        I18nConfig, MessagesConfig, EmailConfig, VersionConfig
├── controller/    MyController, FormController, SubscriptionController, LanguageController,
│                  FilesController, GlobalExceptionHandler, LanguageAdvice
├── domain/        Composer, MusicalPiece, Subscriber, Instrumentation, Language
├── dto/           ComposerDto, SubscriberDto, SearchDto
├── exception/     excepciones propias del dominio
├── repository/    CsvBackedRepository<T, K> y sus implementaciones
├── service/       ComposerService, SubscriberService, EmailService, FileStorageService
└── util/          Csv (lector/escritor RFC 4180)

src/main/resources
├── data/          CSV iniciales (14 compositores, 33 obras)
├── i18n/          mensajes_es.properties, mensajes_va.properties
├── config/        email.properties, version.properties
└── templates/     vistas Thymeleaf
```

## 🚀 Puesta en marcha

**Requisitos:** JDK 17 o superior. No hace falta tener Maven instalado (el proyecto incluye el *wrapper*).

```bash
git clone https://github.com/ismazene/composers-docker.git
cd composers-docker
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Abre **http://localhost:8081**. La primera vez se crea la carpeta `data/` con los CSV iniciales.

<details>
<summary><b>Correo de las suscripciones (opcional)</b></summary>

El envío usa Gmail con una contraseña de aplicación. Las credenciales se leen de variables de entorno y nunca se guardan en el repositorio:

```bash
export MAIL_USERNAME=tu_cuenta@gmail.com
export MAIL_PASSWORD=contraseña_de_aplicacion
```

Sin ellas la aplicación funciona igual; solo se registra en el log que no se ha podido enviar el correo.
</details>

### 🐳 Docker

```bash
docker build -t my-favourite-composer .
docker run -p 8080:8080 my-favourite-composer
```

El `Dockerfile` es *multi-stage*: compila con Maven y ejecuta el jar sobre un JRE. Con el perfil `docker` la aplicación escucha en el **8080**. `Dockerfile.local` es una versión sencilla que copia el jar ya generado con `./mvnw clean package`.

## 🧪 Tests

```bash
./mvnw test
```

20 tests de integración con **JUnit 5 + MockMvc**. Cubren los repositorios y la carga de CSV, el CRUD por URI, los DTOs y sus validaciones, los atributos ocultos, las reglas de negocio, los filtros, los ficheros de configuración, las suscripciones y la versión en valenciano. Usan una carpeta temporal y no tocan `data/`.

## 🏷 Versiones

Cada entrega está marcada con una etiqueta y tiene su *release*:

| Versión | Unidad | Contenido | Código |
|:---:|---|---|:---:|
| **v2.9** | U5 · Repositorios | Entidades con Lombok, repositorios en memoria, DTOs con records, filtros, atributos ocultos, ficheros de configuración, logs, i18n ES/VA | [`v2.9`](https://github.com/ismazene/composers-docker/tree/v2.9) |
| **v2.5** | U4 · Capa de servicio | Servicios y CRUD sobre CSV, gestión de errores con `@ControllerAdvice`, subida de imágenes, suscripciones con correo, Docker | [`v2.5`](https://github.com/ismazene/composers-docker/tree/v2.5) |

La memoria de la v2.9, con la explicación de cada actividad, está en [`docs/memoria`](docs/memoria/memoria-v2.9-unidad5.pdf).

## 🛠 Tecnologías

Java 17 · Spring Boot 4 (Web MVC, Validation, Mail) · Thymeleaf · Bootstrap 5 (WebJars) · Lombok · SLF4J / Logback · JUnit 5 · MockMvc · Maven · Docker

## 👤 Autor

**Ismael Zeneddine** · 2º DAW · IES Mutxamel (Alicante)
[GitHub @ismazene](https://github.com/ismazene)
