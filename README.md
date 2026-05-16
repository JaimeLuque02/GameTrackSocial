# GameTrack Social

Aplicación Android desarrollada en Kotlin y Jetpack Compose orientada a la gestión de bibliotecas de videojuegos y a la interacción social entre usuarios.

## Descripción

GameTrack Social nace con el objetivo de reunir en una sola aplicación varias necesidades habituales de los jugadores:

- descubrir videojuegos reales desde un catálogo conectado a IGDB;
- guardar títulos en una biblioteca personal persistente;
- mantener un perfil social propio con código de amigo;
- añadir amigos, consultar sus perfiles y ver sus bibliotecas públicas;
- conversar mediante mensajes privados;
- crear y consultar eventos o quedadas.

La aplicación se ha planteado como un proyecto académico de Desarrollo de Aplicaciones Multiplataforma, con una arquitectura moderna y modular basada en MVVM, repositorios y sincronización local/remota.

## Funcionalidades principales

- Inicio de sesión con correo electrónico y contraseña.
- Inicio de sesión con cuenta de Google.
- Catálogo de videojuegos por secciones desde IGDB.
- Búsqueda manual de juegos por nombre.
- Ficha detallada de cada juego.
- Biblioteca personal con alta y baja de videojuegos.
- Perfil propio editable.
- Sistema de amistad mediante código de amigo.
- Solicitudes de amistad con aceptación o rechazo.
- Consulta de perfiles de amigos y bibliotecas públicas.
- Bandeja de conversaciones y chat privado.
- Creación y consulta de eventos sociales.

## Tecnologías utilizadas

- Kotlin
- Jetpack Compose
- Navigation Compose
- Firebase Authentication
- Cloud Firestore
- Room
- Retrofit
- Coil
- Gradle Kotlin DSL

## Arquitectura del proyecto

El proyecto sigue una arquitectura MVVM con separación por capas:

- `data/`: acceso a datos locales y remotos.
- `data/local/room/`: persistencia local con Room.
- `data/remote/`: integración con Twitch/IGDB.
- `data/repository/`: lógica de acceso y sincronización de datos.
- `ui/`: pantallas, componentes y ViewModels.
- `di/`: contenedor de dependencias de la aplicación.

## Estructura funcional

Los módulos principales de la aplicación son:

- `Auth`: acceso con Firebase.
- `Inicio`: descubrimiento de juegos y catálogo.
- `Biblioteca`: colección personal del usuario.
- `Social`: amistades, perfiles y bibliotecas públicas.
- `Mensajes`: conversaciones privadas entre amigos.
- `Eventos`: creación y consulta de quedadas.

## Configuración del proyecto

### Requisitos previos

- Android Studio actualizado.
- SDK de Android configurado.
- Proyecto de Firebase con Authentication y Firestore activos.
- Credenciales válidas de IGDB/Twitch.

### Archivos y credenciales locales necesarias

Debes añadir el archivo `google-services.json` dentro de `app/`.

En `local.properties` deben existir estos valores:

```properties
igdb.clientId=TU_CLIENT_ID
igdb.clientSecret=TU_CLIENT_SECRET
firebase.webClientId=TU_WEB_CLIENT_ID
```

## Cómo ejecutar la aplicación

1. Clona el repositorio.
2. Abre el proyecto en Android Studio.
3. Añade `google-services.json` en la carpeta `app/`.
4. Configura `local.properties` con las claves necesarias.
5. Sincroniza Gradle.
6. Ejecuta la app en emulador o dispositivo físico.

## Estado actual del proyecto

La versión actual del proyecto incluye autenticación, catálogo de juegos, biblioteca personal, sistema de amistad, perfiles, mensajería y eventos. El antiguo módulo de intercambio ya no forma parte del alcance funcional final.

## Control de versiones

El repositorio se organiza siguiendo una estrategia simple basada en:

- `main` como rama principal estable;
- ramas de trabajo por funcionalidad o documentación;
- commits descriptivos que reflejan cambios concretos del proyecto.

## Autor

Jaime Luque Pérez

