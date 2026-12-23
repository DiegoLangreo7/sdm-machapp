```text
+--------------------------------------------------------------+
|                                                              |
|      _       _     __  __   _   ___ _  _   _   ___ ___       |
|     | |_   _| |   |  \/  | /_\ / __| || | /_\ | _ \ _ \      |
|     | |=====| |   | |\/| |/ _ \ (__| __ |/ _ \|  _/  _/      |
|     |_|     |_|   |_|  |_/_/ \_\___|_||_/_/ \_\_| |_|        |
|                                                              |
|     > Tu guia y herramienta definitiva para el gimnasio      |
|                                                              |
+--------------------------------------------------------------+
```

---

## Qué es

**MachApp** es una aplicación móvil nativa para Android diseñada para digitalizar y optimizar tu entrenamiento en el gimnasio, sustituyendo la libreta tradicional por un asistente completo de rutinas, progreso y comunidad.

### Características principales

- **Gestión de rutinas:** creación y edición personalizada de rutinas y ejercicios, biblioteca de ejercicios y organización flexible por días o grupos musculares.
- **Comunidad y colaboración:** explora rutinas y comparte o importa entrenamientos al instante mediante generación (`ZXing`) y escaneo de códigos QR (`CameraX` + `ML Kit`).
- **Seguimiento de progreso:** calendario de actividad diaria, control histórico de peso con gráficos (`MPAndroidChart`), podómetro en segundo plano y notificaciones programables de entrenamiento (`WorkManager`).
- **Experiencia de usuario:** sincronización en la nube con Firebase, modo oscuro nativo, soporte multilenguaje (español e inglés) y diseño Material.

### Arquitectura (MVVM)

```text
+-------------------------------------------------------+
|                       UI LAYER                        |
|   [ Activity ]      [ Fragment ]      [ Adapter ]     |
|     (ViewBinding / Material / Jetpack Navigation)     |
+--------------------------+----------------------------+
                           |
                           v
+-------------------------------------------------------+
|                    VIEWMODEL LAYER                    |
|               ViewModel (Coroutines / Flow)           |
+--------------------------+----------------------------+
                           |
                           v
+-------------------------------------------------------+
|                   REPOSITORY LAYER                    |
|              Acceso unificado a los datos             |
+------------+-----------------------------+------------+
             |                             |
             v                             v
+-------------------------+   +-------------------------+
|    Room + DataStore     |   |   Firebase (Remoto)     |
|        (Local)          |   |   Auth & Firestore      |
+-------------------------+   +-------------------------+
```

```text
sdm-machapp/
|-- build.gradle.kts / settings.gradle.kts
|-- gradle/libs.versions.toml
+-- app/
    |-- build.gradle.kts           # minSdk 29 (Android 10) / targetSdk 35
    |-- google-services.json       # Configuracion cliente de Firebase
    +-- src/main/java/com/example/machapp/
        |-- auth/                  # Autenticacion y recuperacion de contrasena
        |-- workout/               # Rutinas, ejercicios y compartir con QR
        |-- calendar/              # Agenda diaria y calendario
        |-- progress/              # Control de peso y graficos
        |-- profile/               # Perfil, idioma, tema y notificaciones
        |-- services/              # Podometro y workers en segundo plano
        |-- data/                  # Room (local) y Firebase Firestore (remoto)
        +-- menu/ & util/          # Navegacion y utilidades
```

---

## Tecnologías

![Android](https://img.shields.io/badge/Android-API%2029%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=black)
![Room](https://img.shields.io/badge/Jetpack-Room%20%7C%20WorkManager-4285F4?style=flat-square)
![CameraX](https://img.shields.io/badge/QR-CameraX%20%7C%20ML%20Kit%20%7C%20ZXing-555555?style=flat-square)
![Gradle](https://img.shields.io/badge/Gradle-Kotlin%20DSL-02303A?style=flat-square&logo=gradle&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)

- **Core y Build:** Kotlin `2.0.21`, Android API `29+` (Android 10, target API `35`), Gradle Kotlin DSL + KSP.
- **Jetpack y Arquitectura:** MVVM, ViewModel, Coroutines, Room, DataStore, WorkManager, Jetpack Navigation (Safe Args) y ViewBinding.
- **Backend y Nube:** Firebase Authentication, Cloud Firestore y Firebase Analytics.
- **UI y Utilidades:** Material Components, MPAndroidChart, Coil, CameraX, Google ML Kit Barcode Scanning y ZXing.

---

## Cómo probarlo

### Requisitos

- **Android Studio** reciente con **JDK 11 o superior**.
- Dispositivo físico o emulador con **Android 10 (API 29) o superior** y conexión a Internet.

### Ejecución

```bash
git clone https://github.com/DiegoLangreo7/sdm-machapp.git
```

1. Abre el proyecto en **Android Studio** y espera a que finalice la sincronización de Gradle.
2. *(Opcional)* Si deseas usar tu propio backend, sustituye `app/google-services.json` por el de tu proyecto en Firebase Console (con **Authentication** y **Firestore** habilitados).
3. Selecciona un emulador o dispositivo y ejecuta el módulo `app`.

---

## Autores

- **Diego García González** ([@DiegoLangreo7](https://github.com/DiegoLangreo7))
- **Sergio García**
- **David González**
