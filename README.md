# MachApp

<div align="center">

**Tu guía y herramienta definitiva para el gimnasio.**

[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)](https://www.android.com/)
[![Language](https://img.shields.io/badge/Language-Kotlin-purple.svg)](https://kotlinlang.org/)
[![API](https://img.shields.io/badge/API-24%2B-brightgreen.svg)](https://android-arsenal.com/api?level=24)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

*Transforma tu experiencia de entrenamiento con la aplicación que sustituye tu libreta de gimnasio*
</div>

---

## Tabla de Contenidos

- [Acerca del Proyecto](#acerca-del-proyecto)
- [Características Principales](#características-principales)
- [Tecnologías](#tecnologías)
- [Requisitos](#requisitos)
- [Arquitectura](#arquitectura)
- [Capturas de Pantalla](#capturas-de-pantalla)
- [Roadmap](#roadmap)
- [Licencia](#licencia)

---

## Acerca del Proyecto

**MachApp** es una aplicación móvil nativa para Android diseñada específicamente para entusiastas del fitness que buscan digitalizar y optimizar su experiencia de entrenamiento. La aplicación actúa como tu asistente personal en el gimnasio, permitiéndote gestionar rutinas, medir progreso y conectar con una comunidad de deportistas.

### ¿Por qué MachApp?

- **Adiós al papel**: Digitaliza completamente tus rutinas de entrenamiento
- **Accesibilidad total**: Accede a tus datos desde cualquier lugar, en cualquier momento
- **Comunidad activa**: Comparte y descubre rutinas con otros usuarios
- **Seguimiento inteligente**: Visualiza tu progreso con gráficos y estadísticas
- **Privacidad garantizada**: Tus datos están seguros en la nube

---

## Características Principales

### Gestión de Rutinas

- **Creación personalizada**: Diseña rutinas adaptadas a tus objetivos específicos
- **Editor intuitivo**: Interfaz amigable para añadir, modificar y eliminar ejercicios
- **Biblioteca de ejercicios**: Amplio catálogo de ejercicios con descripciones detalladas
- **Organización flexible**: Agrupa ejercicios por días, grupos musculares o tipo de entrenamiento

### Comunidad y Colaboración

- **Explora rutinas**: Accede a rutinas creadas por especialistas y la comunidad
- **Compartir con QR**: Genera códigos QR únicos para compartir rutinas instantáneamente
- **Escáner integrado**: Importa rutinas de otros usuarios escaneando sus códigos QR
- **Favoritos**: Guarda rutinas de la comunidad que te inspiren

### Seguimiento de Progreso

- **Calendario de actividad**: Visualiza tu consistencia y los entrenamientos completados
- **Control de peso**: Registra y analiza la evolución de tu peso corporal con gráficos históricos
- **Podómetro integrado**: Monitoriza tus pasos diarios automáticamente en segundo plano
- **Estadísticas detalladas**: Analiza tu rendimiento con métricas personalizadas

### Experiencia de Usuario

- **Sincronización en la nube**: Respaldo automático con Firebase para nunca perder tus datos
- **Modo oscuro nativo**: Interfaz adaptativa que cuida tu vista y ahorra batería
- **Multilenguaje**: Soporte completo para Español e Inglés
- **Diseño Material**: Interfaz moderna siguiendo las guías de Material Design

---

## Tecnologías

### Core

- **Lenguaje**: [Kotlin](https://kotlinlang.org/) - Lenguaje oficial para desarrollo Android
- **SDK Mínimo**: API 24 (Android 7.0 Nougat)
- **SDK Target**: API 34 (Android 14)

### Arquitectura y Patrones

- **MVVM** (Model-View-ViewModel) - Separación clara de responsabilidades
- **Repository Pattern** - Abstracción de fuentes de datos
- **LiveData & Flow** - Manejo reactivo de datos
- **Jetpack Navigation** - Navegación entre fragmentos y actividades

### Bibliotecas Principales

#### Firebase & Backend
- **Firebase Authentication** - Autenticación de usuarios
- **Firebase Firestore** - Base de datos NoSQL en tiempo real
- **Firebase Storage** - Almacenamiento de archivos en la nube
- **Firebase Cloud Messaging** - Notificaciones push

#### Jetpack Components
- **Room Database** - Persistencia local de datos
- **ViewModel** - Gestión del ciclo de vida
- **LiveData** - Datos observables
- **Data Binding** - Vinculación de datos con UI
- **WorkManager** - Tareas en segundo plano

#### UI/UX
- **Material Components** - Componentes de diseño Material
- **ViewPager2** - Navegación por pestañas
- **RecyclerView** - Listas eficientes
- **MPAndroidChart** - Gráficos y estadísticas

#### Utilidades
- **Google ML Kit** - Escaneo de códigos QR/Barcode
- **ZXing** - Generación de códigos QR
- **Glide** - Carga y caché de imágenes
- **Retrofit** - Cliente HTTP (si aplica)

### Build System

- **Gradle KTS** (Kotlin DSL) - Sistema de construcción moderno
- **KSP** (Kotlin Symbol Processing) - Procesamiento de anotaciones optimizado

---

## Requisitos

### Para Usuarios

- Dispositivo Android con API 24+ (Android 7.0 o superior)
- Conexión a Internet para sincronización en la nube
- Cuenta de Google (opcional, para autenticación)
- Aproximadamente 50 MB de espacio libre

### Para Desarrolladores

- **Android Studio**: Hedgehog | 2023.1.1 o superior
- **JDK**: 17 o superior
- **Gradle**: 8.0+
- **Kotlin**: 1.9+
- Cuenta de Firebase con proyecto configurado

---

## Arquitectura

MachApp sigue el patrón **MVVM (Model-View-ViewModel)** recomendado por Google para aplicaciones Android modernas.

```
┌───────────────────────────────────────────────────────┐
│                         UI LAYER                      │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐             │
│  │ Activity │  │ Fragment │  │  Adapter │             │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘             │
│       │             │              │                  │
│       └─────────────┴──────────────┘                  │
│                     │                                 │
├─────────────────────┼─────────────────────────────────┤
│                     ▼                                 │
│              VIEWMODEL LAYER                          │
│         ┌──────────────────────┐                      │
│         │   ViewModel          │                      │
│         │  (LiveData/Flow)     │                      │
│         └──────────┬───────────┘                      │
│                    │                                  │
├────────────────────┼──────────────────────────────────┤
│                    ▼                                  │
│              DOMAIN LAYER                             │
│         ┌──────────────────────┐                      │
│         │   Repository         │                      │
│         └──────────┬───────────┘                      │
│                    │                                  │
├────────────────────┼──────────────────────────────────┤
│                    ▼                                  │
│               DATA LAYER                              │
│    ┌──────────────┐      ┌──────────────┐             │
│    │ Room Database│      │   Firebase   │             │
│    │  (Local)     │      │  (Remote)    │             │
│    └──────────────┘      └──────────────┘             │
└───────────────────────────────────────────────────────┘
```

### Componentes Clave

- **UI Layer**: Activities, Fragments y Adapters que muestran datos al usuario
- **ViewModel**: Gestiona el estado de la UI y sobrevive a cambios de configuración
- **Repository**: Punto único de acceso a datos, abstrae fuentes locales y remotas
- **Data Sources**: Room (local) y Firebase (remoto)

---

## Capturas de Pantalla

> *Próximamente se añadirán capturas de pantalla de la aplicación mostrando las funcionalidades principales.*

---

## Roadmap

### Versión 1.0 (Actual)

- [x] Gestión de rutinas
- [x] Agenda diaria de ejercicios
- [x] Sincronización con Firebase
- [x] Compartir rutinas con QR
- [x] Modo oscuro
- [x] Podómetro integrado
- [x] Control de peso

### Futuro

- [ ] Versión para iOS
- [ ] Integración con nutrición y dietas
- [ ] Marketplace de entrenadores certificados
- [ ] Sugerencias y buenas prácticas a la hora de entrenar
- [ ] Guía de ejercicios

---

## Licencia

Este proyecto está bajo la Licencia MIT. Consulta el archivo [LICENSE](LICENSE) para más detalles.

```
MIT License

Copyright (c) 2026 MachApp

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

<div align="center">

**⭐ Si te gusta MachApp, ¡dale una estrella en GitHub! ⭐**

Hecho con ❤️ para la comunidad fitness

</div>
