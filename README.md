# StrechBreak — HUD Espacial de Fuerza, Cardio & Pausa Activa

![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-9D5CFF?logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLite_Local-FF334B?logo=sqlite&logoColor=white)
![Health Connect](https://img.shields.io/badge/Health_Connect-Samsung_Health_%2F_Galaxy_Fit-FF52C8?logo=android&logoColor=white)
![Activity Recognition](https://img.shields.io/badge/Activity_Recognition-Google_Play_Services-388BFF?logo=google&logoColor=white)
![Android SDK](https://img.shields.io/badge/SDK-Min_29_%7C_Target_35-0A0E1A?logo=android&logoColor=white)

**StrechBreak** es una aplicación Android nativa construida en **Kotlin + Jetpack Compose** que unifica en un solo panel el entrenamiento de fuerza, la actividad cardiovascular diaria de tu reloj inteligente y la higiene postural frente a la pantalla. Hecha como proyecto personal por Kendall Andres Rodriguez Castro, inspirada en la app Fitness con la que cuentan los personajes en GTA VI.

### El problema que resuelve
Quienes combinan trabajo o estudio prolongado con entrenamiento físico suelen enfrentar tres fricciones desconectadas:
1. **Sobreentrenamiento muscular** por olvidar cuántas horas de descanso lleva cada grupo muscular.
2. **Métricas dispersas** entre relojes inteligentes (como Galaxy Fit / Samsung Health) y sesiones sin reloj, mostradas como números crudos difíciles de interpretar de un vistazo.
3. **Recordatorios de descanso "ciegos"** que interrumpen incluso cuando vas manejando, en transporte público o caminando, sin adaptar los estiramientos a la postura real con la que usas el teléfono.

StrechBreak resuelve los tres frentes mediante un **HUD de atributos con estética Spatial UI**, persistencia 100 % local y servicios contextuales de bajo consumo.

---

## Características principales

### 1. Estética Spatial UI & HUD de 3 Pilares
- Interfaz oscura profunda (`#05070D`) con iluminación ambiental reactiva según el módulo activo, tarjetas translúcidas con borde especular (`SpatialGlassCard`), encabezados circulares unificados (`SpatialScreenHeader`) y barra de navegación flotante en cápsula (`FloatingSpatialNavBar`).
- **Paleta de alto contraste libre de verde:**
  - **Fuerza (`#FF334B` Rojo Carmesí):** grupos musculares entrenados en los últimos 7 días.
  - **Cardio (`#FF52C8` Rosado Magenta):** pasos, distancia y minutos activos del día.
  - **Movilidad (`#388BFF` Azul Espacial):** pausas activas y rutinas posturales completadas hoy.
  - **Acento Global (`#9D5CFF` Violeta):** foco interactivo, sincronización y controles globales.

### 2. Fuerza con Cooldown de Recuperación de 48 h
- Panel de estado en tiempo real para **Piernas, Pecho, Espalda, Hombros, Brazos y Core**.
- Cálculo automático de recuperación fisiológica tras cada sesión:
  - `< 24 h`: **Reciente** (descanso prioritario).
  - `24 h – 47 h`: **Recuperando** (cuenta regresiva de horas restantes).
  - `>= 48 h` o sin registros recientes: **Listo para entrenar**.
- Diálogo preventivo de confirmación si intentas entrenar un grupo que aún está en ventana de recuperación, registro detallado de ejercicios (series, repeticiones y peso en kg) e historial filtrable por músculo o fecha.

### 3. Cardio + Galaxy Fit vía Android Health Connect
- Integración nativa y exclusiva con **Android Health Connect** (`StepsRecord`, `DistanceRecord`, `TotalCaloriesBurnedRecord`, `ExerciseSessionRecord` y `HeartRateRecord`) sin depender de SDKs propietarios.
- Agregación de día completo en zona horaria local (`00:00 – 24:00`) compatible con el bloque diario de pasos de **Samsung Health**, formato adaptativo de distancia (`2` decimales para tramos `< 1.0 km` y `1` decimal desde `1.0 km`) y refresco automático en `ON_RESUME`.
- ** Motor de resúmenes en lenguaje natural:** traduce tus registros en frases directas (*"Hoy hiciste 1 h 15 min de bicicleta (22.4 km)"*, *"Hoy caminaste 3.2 km"*, *"Hoy llevas 5,420 pasos registrados"*) y permite registrar cardio manual cuando entrenas sin reloj.

### 4. Monitor Sedentario Inteligente & Postura Contextual (Galaxy Buds + Sensores)
- Servicio en primer plano (`ScreenTimerService` de tipo `specialUse`) que contabiliza el tiempo continuo de pantalla encendida (15 s modo prueba, 30, 45 o 60 min) y reinicia el ciclo automáticamente tras superar el tiempo de gracia con pantalla apagada.
- **Pausa automática en movimiento:** usa **Activity Recognition Transition API** para pausar el conteo cuando detecta `IN_VEHICLE`, `WALKING`, `RUNNING` u `ON_BICYCLE`, evitando falsas alertas en traslados.
- **Recomendación anatómica inteligente:**
  - Muestreo puntual de `Sensor.TYPE_GRAVITY` (con desregistro inmediato para cuidar la batería) que clasifica si miras hacia abajo (`Cuello`), sostienes el teléfono al frente (`Brazos y Hombros`) o mantienes postura neutra (`Espalda`).
  - Integración opcional mediante `BudsPostureListenerService` (`NotificationListenerService`) que detecta notificaciones de postura cervical emitidas por **Samsung Wearable / Galaxy Buds** y prioriza de inmediato la rutina guiada de cuello.

---

## Arquitectura

El proyecto sigue una arquitectura **MVVM limpia y reactiva** con separación estricta entre interfaz declarativa, casos de uso puros en Kotlin (testeables en JVM sin emulador), repositorios locales y servicios del sistema:

```mermaid
flowchart TD
    subgraph UI["Capa UI (Jetpack Compose + Spatial UI)"]
        Home["HomeScreen (HUD 3 Barras)"]
        Strength["StrengthScreen (Cooldown 48h)"]
        Cardio["CardioScreen (Resumen + Sesiones)"]
        Stretch["StretchScreen & StretchSessionScreen"]
    end

    subgraph VM["ViewModels (Unidirectional Data Flow)"]
        HomeVM["HomeViewModel (StateFlow)"]
        StrengthVM["StrengthViewModel (StateFlow)"]
        CardioVM["CardioViewModel (StateFlow)"]
        StretchVM["StretchViewModel & SessionViewModel"]
    end

    subgraph Domain["Capa Domain (Reglas Puras Kotlin)"]
        MuscleUC["CalculateMuscleRecoveryUseCase"]
        CardioUC["GenerateCardioSummaryUseCase"]
        TimerPolicy["ScreenTimerPolicy"]
    end

    subgraph Data["Capa Data (Persistencia & Salud Local)"]
        RoomDB["Room Database (Fuerza, Cardio Manual, Pausas)"]
        DataStore["Preferences DataStore (Límites, Horario, Flags)"]
        HC["HealthConnectManager (Pasos, Sesiones, BPM, Kcal)"]
    end

    subgraph Services["Servicios Contextuales en Segundo Plano"]
        TimerSvc["ScreenTimerService (Foreground specialUse + Gravity)"]
        ActRec["ActivityTransitionReceiver (ActivityRecognition API)"]
        BudsSvc["BudsPostureListenerService (Galaxy Buds Opcional)"]
        StateHolder["MonitorStateHolder (Estado Reactivo Compartido)"]
    end

    Home --> HomeVM
    Strength --> StrengthVM
    Cardio --> CardioVM
    Stretch --> StretchVM

    HomeVM --> MuscleUC
    HomeVM --> CardioUC
    HomeVM --> StateHolder
    StrengthVM --> MuscleUC
    StrengthVM --> RoomDB
    CardioVM --> CardioUC
    CardioVM --> HC
    CardioVM --> RoomDB
    StretchVM --> DataStore
    StretchVM --> RoomDB
    StretchVM --> StateHolder

    TimerSvc --> TimerPolicy
    TimerSvc --> DataStore
    TimerSvc --> StateHolder
    ActRec --> StateHolder
    BudsSvc --> StateHolder
```

### Estructura de paquetes principal
```text
app/src/main/java/com/example/strechbreak/
├── data/
│   ├── health/         # HealthConnectManager (agregación diaria y lectura de sesiones)
│   ├── local/          # AppDatabase, Converters, DAOs y entidades Room
│   ├── preferences/    # UserPreferencesRepository (Preferences DataStore)
│   └── repository/     # StrengthRepository, CardioRepository, StretchRepository
├── domain/
│   ├── model/          # Modelos inmutables (MuscleGroup, CardioType, MonitorStatus, PostureZone)
│   └── usecase/        # CalculateMuscleRecoveryUseCase, GenerateCardioSummaryUseCase, ScreenTimerPolicy
├── service/            # ScreenTimerService, ActivityTransitionReceiver, BudsPostureListenerService, NotificationHelper
└── ui/
    ├── components/     # Sistema de diseño Spatial UI (SpatialGlassCard, SpatialStatBar, FloatingSpatialNavBar...)
    ├── home/           # HUD principal e indicadores en vivo
    ├── strength/       # Cuadrícula muscular 2x3, alertas de cooldown e historial
    ├── cardio/         # Resumen en lenguaje natural, tarjeta Health Connect y registro manual
    ├── stretch/        # Configuración del monitor, vínculo Galaxy Buds y reproductor guiado de estiramientos
    ├── health/         # PermissionsRationaleActivity (privacidad Health Connect Android 13–15)
    ├── navigation/     # AppNavHost y rutas tipadas
    └── theme/          # Paleta Spatial UI, tipografía y tema Material 3
```

---

## Capturas de pantalla

| Inicio / HUD Espacial | Fuerza y Recuperación (48 h) | Cardio & Galaxy Fit | Pausa Activa & Postura |
| :---: | :---: | :---: | :---: |
| ![Inicio HUD](docs/screenshots/home.png) | ![Fuerza](docs/screenshots/strength.png) | ![Cardio](docs/screenshots/cardio.png) | ![Pausa Activa](docs/screenshots/stretch.png) |

---

## Requisitos y Compilación Rápida

- **Android Studio:** Ladybug / Meerkat o superior.
- **JDK:** 17 o 21.
- **Dispositivo físico recomendado:** Android 10 (API 29) a Android 15 (API 35) para probar sensores de gravedad, reconocimiento de actividad y Health Connect.

```bash
# 1. Clonar el repositorio
git clone https://github.com/Kendrc31/StrechBreak.git
cd StrechBreak

# 2. Ejecutar la suite de pruebas unitarias (cooldown 48h, resúmenes cardio y reglas del monitor)
./gradlew testDebugUnitTest

# 3. Compilar el APK de depuración
./gradlew assembleDebug
```

El APK generado se ubicará en `app/build/outputs/apk/debug/app-debug.apk`.

---

## Cómo activar la sincronización de Samsung Health (Galaxy Fit) con Health Connect

1. **Verifica Health Connect en tu teléfono:**
   - En **Android 14 y 15**, Health Connect viene integrado en el sistema (*Ajustes > Seguridad y privacidad > Privacidad > Health Connect*).
   - En **Android 10 a 13**, instálalo desde Google Play Store si aún no aparece instalado.
2. **Conecta Samsung Health como fuente de escritura:**
   - Abre **Samsung Health** > menú `⋮` > **Ajustes** > **Health Connect**.
   - Concede permisos a Samsung Health para sincronizar pasos, ejercicios, distancia, ritmo cardíaco y calorías.
3. **Vincula StrechBreak en modo lectura:**
   - En **StrechBreak**, abre la pestaña **Cardio** y toca **Conectar Health Connect**.
   - Autoriza los permisos de lectura solicitados. Tus pasos diarios del Galaxy Fit y tus sesiones recientes aparecerán automáticamente tanto en **Cardio** como en la barra **Cardio** del HUD principal.

### Permisos opcionales en Android 13–15
- **Notificaciones (`POST_NOTIFICATIONS`) y Actividad Física (`ACTIVITY_RECOGNITION`):** si decides denegarlos, la app nunca se bloquea; muestra un aviso discreto con acceso directo a Ajustes por si deseas habilitarlos después.
- **Alertas de cuello de Galaxy Buds (`NotificationListenerService`):** 100 % opcional. Si instalas el APK manualmente en Android 13–15 y el interruptor en *Acceso a notificaciones* aparece deshabilitado por seguridad del sistema, abre *Ajustes > Aplicaciones > StrechBreak > menú `⋮` > Permitir ajustes restringidos* y vuelve a activarlo.
