# Plan de Desarrollo: App Fitness & Pausa Activa (Android Nativo)

## Objetivo
Construir una aplicación Android nativa en Kotlin + Jetpack Compose con estética moderna inspirada en un HUD de estadísticas estilo videojuego (modo oscuro grafito, acentos neón sobrios y 3 barras de atributos: **Fuerza**, **Cardio** y **Movilidad**).

La app combina:
1. Registro de entrenamientos de fuerza por grupo muscular con control de recuperación (cooldown) para evitar sobreentrenar el mismo músculo en días seguidos.
2. Seguimiento de cardio y actividad diaria sincronizado desde Samsung Health (Galaxy Fit) vía Health Connect, presentado con resúmenes en lenguaje natural.
3. Monitor inteligente de tiempo de pantalla (30 min sedentario) que se pausa en vehículo/movimiento y sugiere ejercicios de postura (enfocados en **cuello, espalda y brazos**) según la posición detectada por los Galaxy Buds 4 o el ángulo del teléfono.

---

## Reglas Técnicas Obligatorias
- **Lenguaje y UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose.
- **Arquitectura:** MVVM limpia (`data/`, `domain/`, `service/`, `ui/`), `StateFlow` y Coroutines.
- **Persistencia:** Room (entrenamientos de fuerza, cardio manual, historial de pausas/estiramientos) y Preferences DataStore (configuración).
- **Reloj / Samsung Health:** Usar EXCLUSIVAMENTE **Android Health Connect** (`androidx.health.connect:connect-client`). NO usar SDK privado de Samsung Health.
- **Detección de movimiento/vehículo:** Usar **Google Play Services Activity Recognition Transition API** (`com.google.android.gms:play-services-location`).
- **Integración con Galaxy Buds 4 (Cuello):** Implementar un `NotificationListenerService` opcional que detecte notificaciones de postura/cuello emitidas por el paquete de Galaxy Buds / Samsung Wearable para priorizar o disparar rutinas de cuello.
- **Detección de postura de respaldo:** Usar `SensorManager` (`TYPE_GRAVITY` / acelerómetro) con muestreo de bajo consumo (ej. 1 lectura cada 30 segundos solo con pantalla encendida) para inferir si el usuario está mirando hacia abajo, sosteniendo el teléfono o en postura fija.
- **SDK:** Min SDK 29 (Android 10) | Target SDK 35.
- **Gradle:** Kotlin DSL (`build.gradle.kts`) y Version Catalog (`libs.versions.toml`).

---

## Módulos y Pantallas (Bottom Navigation de 4 Tabs + Pantalla Modal)

### 1. Inicio / HUD (`HomeScreen`)
- **3 barras de atributos estilo HUD:**
    - **Fuerza:** progreso basado en sesiones/grupos musculares trabajados en la semana.
    - **Cardio:** progreso basado en pasos y minutos/distancia activos del día (Health Connect + manual).
    - **Movilidad:** progreso basado en pausas activas y estiramientos completados hoy.
- **Tarjeta del Monitor de Pantalla:** tiempo continuo actual, estado de actividad (*Contando — Quieto*, *Pausado — En vehículo*, *Pausado — En movimiento*, *Detenido*), postura dominante detectada y botón rápido Iniciar/Detener.
- **Resumen rápido del día:** tarjetas breves con la actividad del Galaxy Fit (ej. *"Hoy caminaste 3.4 km"*) y qué grupos musculares están listos vs. en recuperación.

### 2. Fuerza y Recuperación (`StrengthScreen`)
- **Panel de estado por grupo muscular:** Piernas, Pecho, Espalda, Hombros, Brazos, Core.
    - Cada grupo calcula el tiempo transcurrido desde su último registro y muestra estado visual:
        - **En recuperación** (rojo/naranja): entrenado hace menos de 48h (ej. *"Entrenado hoy — Descansar mañana"*).
        - **Listo para entrenar** (verde): han pasado más de 48h o sin registro reciente.
    - Si el usuario intenta registrar un grupo muscular que está en recuperación (ej. Piernas al día siguiente), mostrar un aviso amigable de confirmación antes de guardar.
- **Registro de sesión y ejercicios:** permite marcar el grupo muscular trabajado en el día y agregar los ejercicios específicos realizados (nombre del ejercicio, series, repeticiones y peso opcional en kg).
- **Historial:** lista cronológica filtrable por grupo muscular o fecha.

### 3. Cardio y Actividades (`CardioScreen`)
- **Resumen diario en lenguaje natural:** bloque destacado arriba que traduce las actividades del día en frases claras e independientes del tipo de ejercicio:
    - Ejemplos dinámicos: *"Hoy hiciste 1 h 15 min de bicicleta"*, *"Hoy caminaste 3.2 km"*, *"Hoy corriste 5.0 km"*, *"Pasos totales: 7,450"*.
- **Sincronización con Health Connect (Galaxy Fit / Samsung Health):**
    - Solicitud limpia de permisos para `StepsRecord`, `ExerciseSessionRecord`, `DistanceRecord`, `TotalCaloriesBurnedRecord` y `HeartRateRecord`.
    - Mapeo de tipos de ejercicio (caminata, carrera, ciclismo, otros) mostrando duración, distancia, calorías y pulso promedio cuando exista.
- **Registro manual:** botón flotante para agregar actividades sin reloj (tipo: Caminar, Correr, Bicicleta, Otro; duración; distancia opcional).

### 4. Pausa Activa (`StretchScreen`)
- **Configuración del monitor:**
    - Límite de uso continuo: 15s (modo prueba), 30 min (por defecto), 45 min, 60 min.
    - Tiempo de gracia con pantalla apagada para reiniciar contador (default: 2 min).
    - Toggle: *"Pausar si estoy en vehículo o en movimiento"* (`ActivityRecognition`).
    - Toggle + botón de acceso directo a ajustes del sistema: *"Vincular alertas de cuello de Galaxy Buds"* (`NotificationListenerService`).
    - Horario activo opcional (ej. 07:00 – 22:00).
- **Catálogo de rutinas rápidas (1 a 3 min)** priorizando las zonas clave:
    - **Cuello (Postura cabeza abajo / Buds):** retracción de mentón (*chin tucks*), inclinación lateral suave, rotación cervical controlada y mirada al horizonte.
    - **Espalda (Postura sentada/encorvada):** levantarse y extensión de espalda de pie, rotación torácica suave, estiramiento de columna con manos entrelazadas arriba.
    - **Brazos y Hombros (Sostener el teléfono):** círculos amplios de hombros hacia atrás, estiramiento de antebrazos y muñecas, apertura de pecho/brazos detrás de la espalda, sacudida y relajación de brazos.
    - **Movilidad Básica Rápida:** levantarse de la silla/cama, estirar todo el cuerpo y caminar 30 segundos.

### 5. Pantalla Modal: "Tiempo de moverse o estirarse" (`StretchSessionScreen`)
- Se abre automáticamente al tocar la notificación de los 30 min (o la alerta interceptada de los Galaxy Buds 4), o manualmente desde `StretchScreen`.
- **Selección contextual inteligente:**
    - Si fue disparada por los **Galaxy Buds 4** o por ángulo prolongado hacia abajo → muestra encabezado contextual (*"Detectamos postura mirando hacia abajo — Enfocate en el cuello"*) y carga ejercicios de **Cuello** + 1 de **Espalda**.
    - Si el uso fue sosteniendo el teléfono al frente → carga ejercicios de **Brazos/Hombros** + **Espalda**.
    - En uso sedentario general → combina **Espalda**, **Brazos** y **Cuello** (empezando por levantarse y cambiar de posición).
- Permite cambiar de zona con chips rápidos (*Cuello / Espalda / Brazos / Todos*), incluye temporizador de cuenta regresiva por ejercicio y botón **"Completar pausa"** que suma a la barra de **Movilidad**, guarda el registro en Room y reinicia el `ScreenTimerService`.

---

## Comportamiento de Servicios en Segundo Plano

### `ScreenTimerService` (Foreground Service `specialUse`)
- Escucha `ACTION_SCREEN_ON`, `ACTION_SCREEN_OFF` y `ACTION_USER_PRESENT`.
- Integra `ActivityRecognition`: si `pauseOnMotion` está activo y el estado es `IN_VEHICLE`, `WALKING`, `RUNNING` o `ON_BICYCLE`, pausa el contador y actualiza la notificación persistente (ej. *"Pausado: en vehículo"*).
- Muestrea ligeramente la inclinación del teléfono (`TYPE_GRAVITY`) mientras cuenta para clasificar la postura predominante (`HEAD_DOWN`, `ARMS_RAISED`, `NEUTRAL`).
- Al alcanzar el tiempo límite, lanza una notificación de alta prioridad con título *"Tiempo de moverse o estirarse"* y botones:
    - **"Estirar ahora"** (abre `StretchSessionScreen` con la zona recomendada según la postura detectada).
    - **"Ya me moví"** (registra pausa rápida y reinicia).
    - **"Posponer 5 min"**.

### `BudsPostureListenerService` (`NotificationListenerService` — opcional)
- Monitorea notificaciones entrantes únicamente de paquetes relacionados con Samsung Wearable / Galaxy Buds (ej. `com.samsung.android.app.watchmanager`, `com.samsung.accessory.budsmgr`, o cualquier paquete que contenga `samsung` + `buds`/`wearable`).
- Si el título o texto contiene palabras clave de estiramiento de cuello (es/en: `"cuello"`, `"estira"`, `"postura"`, `"neck"`, `"stretch"`), notifica al estado interno que la postura prioritaria actual es `NECK` y lanza una notificación propia de la app con acceso directo a la rutina de cuello en `StretchSessionScreen`.
- La app debe funcionar al 100 % aunque el usuario no otorgue este permiso.

---

## Fases de Implementación (Ejecutar en orden)
- **Fase 1:** Dependencias en Gradle, tema oscuro estilo GTA HUD, estructura de paquetes, Room + DataStore, navegación de 4 tabs, módulo completo de **Fuerza con cooldown de recuperación muscular** y **Cardio manual con resumen en lenguaje natural**.
- **Fase 2:** `ScreenTimerService` + `ActivityRecognition` + muestreo ligero de postura + `BudsPostureListenerService` + pantalla modal **"Tiempo de moverse o estirarse"** con rutinas contextuales de Cuello, Espalda y Brazos.
- **Fase 3:** Integración completa con **Health Connect** para leer pasos y ejercicios del Galaxy Fit (Samsung Health), alimentando el resumen en lenguaje natural de Cardio y la barra de Cardio del HUD.
- **Fase 4:** Animaciones en barras de stats, gestión pulida de permisos para Android 13–15, pruebas unitarias de la lógica de recuperación muscular y del temporizador, y generación del `README.md` final.

## Instrucción Inicial
Lee este plan completo. Antes de escribir código, muéstrame la estructura de carpetas propuesta y comienza únicamente con la **Fase 1**, asegurando que el proyecto compile sin errores antes de avanzar a la Fase 2.