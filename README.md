# Nexus Workspace (Android)

Suite modular **offline-first** en Kotlin y Jetpack Compose para móvil y tablet que unifica **11 espacios de productividad, estudio, finanzas, cardio/GPS y bienestar personal** bajo una estética táctico-nocturna **Stark × Doom HUD**, con sincronización multi-dispositivo cifrada de extremo a extremo (**AES-256-GCM**) e integración opcional con **Google Calendar (OAuth 2.0 PKCE)**, **Health Connect (Xiaomi Watch 2 / Wear OS)** y **Gemini Vision API**.

---

## Módulos de la Suite (v4.2)

1. **Mi Horario**: Motor dinámico de horario académico JSON con indicadores en vivo, descansos y detección de solapamientos.
2. **Entreno**: Rutina de 5 días con progreso de series en vivo, relleno rápido desde la última marca (`= Ant`), temporizador automático tras completar serie (`Auto 2m`), notas de técnica desplegables, historial filtrable por día/volumen y backups JSON.
3. **Night Planner**: Captura rápida con hashtags/fechas/prioridad (`#/@/!`), agenda horaria integrada y sincronización bidireccional con Google Calendar.
4. **Enfoque (Kanban)**: Tablero táctil drag-and-drop entre columnas, lista de entregas, calendario y subtareas.
5. **Progreso físico**: Registro quincenal de bioimpedancia corporal (peso, % grasa, masa muscular, metabolismo, grasa visceral) con cálculos automáticos, comparativa de evolución y backup JSON.
6. **Nutrición**: Balance calórico/macros diario, hidratación, análisis de platos con **Foto IA / OCR on-device** y **escáner instantáneo EAN-8/13, GS1-128 / DataMatrix / Digital Link y QR nutricionales directos** (cámara con linterna + importación desde galería).
7. **Fechas**: Cuenta atrás de exámenes, parciales, entregas y hitos clave con selector **«Mirar desde día X»**, hoja de ruta de estudio en 3 fases con % de preparación y registro de calificaciones.
8. **Bóveda rápida E2EE**: Almacén rápido de comandos de sistemas/terminal, conexiones **Lab / SSH**, enlaces y credenciales con ocultación visual (`••••`), copia al portapapeles en 1 toque, etiquetas por asignatura y elementos fijados.
9. **Gastos y suscripciones**: Control mensual de presupuesto, registro de gastos por categoría, gestor de suscripciones y cuotas fijas (mensuales y anuales prorrateadas) con aviso de próximo cobro y desglose porcentual.
10. **Tiempo de uso**: Telemetría diaria por aplicación (`UsageStatsManager`), objetivos diarios, límites personalizados por app, historial de 7 días y backups JSON.
11. **Cardio y Rutas (GPS + Xiaomi Watch 2)**: Grabador GPS en segundo plano estilo Strava inspirado en algoritmos `OpenTracks` (filtrado anti-saltos, auto-pausa, avisos por voz cada km, parciales interpolados, perfil de altitud, mapa oscuro OpenStreetMap y exportación/importación `.GPX`), integrado con **Android Health Connect** para sincronizar pasos, pulso, calorías y entrenos de **Xiaomi Watch 2 / Mi Fitness**.

---

## Arquitectura del Proyecto

```text
app/src/main/java/dev/quintero/nexus/
├── NexusApplication.kt              # Inicialización temprana de configuración local
├── MainActivity.kt                  # Shell de navegación modular y gestión OAuth PKCE
├── core/
│   ├── crypto/SyncCryptoManager.kt  # Derivación PBKDF2-HMAC-SHA256 + cifrado AES-256-GCM
│   ├── database/NexusDatabase.kt    # Room v11 con migraciones 1 -> 11 y DAO por módulo
│   ├── design/                      # Paleta nocturna Material 3 (`NexusTheme`) y `NexusComponents.kt`
│   └── util/                        # Formateo temporal ISO/es-ES, PKCE Base64URL y backups
├── feature/
│   ├── hub/                         # Dashboard principal, Resumen de Hoy (6 KPIs) y sync nube
│   ├── schedule/                    # Horario semanal JSON dinámico y bloques de aula
│   ├── workout/                     # Rutina 5 días, volumen en vivo, temporizador e historial
│   ├── planner/                     # Night Planner y cliente Google Calendar REST v3
│   ├── focus/                       # Tablero Kanban táctil y lista de entregas
│   ├── progress/                    # Tabla y métricas quincenales de progreso físico
│   ├── nutrition/                   # Escáner ML Kit/ZXing (EAN/GS1/QR), Open Food Facts y Gemini/OCR
│   ├── exams/                       # Fechas, cuenta atrás con día X simulado y fases de estudio
│   ├── vault/                       # Bóveda rápida de comandos, SSH Lab, enlaces y secretos
│   ├── finance/                     # Control de gastos mensuales, suscripciones fijas y desglose
│   ├── usage/                       # Telemetría de tiempo de uso, límites diarios e historial
│   └── cardio/                      # GPS tipo Strava, mapa oscuro OSM, GPX y Xiaomi Watch 2 (HC)
└── sync/
    ├── MisCosasSyncModels.kt        # Motor LWW + tombstones deterministas (8 módulos sincronizados)
    └── MisCosasCloudSyncManager.kt  # Orquestador SSE/poll sobre HTTPS cifrado con E2EE
```

---

## Seguridad y Privacidad

* **Sincronización Cifrada (E2EE) en 8 módulos**: *Enfoque*, *Entreno*, *Night Planner*, *Progreso físico*, *Nutrición*, *Fechas*, *Bóveda rápida* y *Gastos y suscripciones*.
  * A partir de un identificador de cuenta y un PIN se deriva en local una clave simétrica de 256 bits mediante **PBKDF2-HMAC-SHA256** (31.000 iteraciones, salt determinista con dominio `nexus:e2ee:v1`).
  * Cada paquete enviado entre móvil y tablet se encapsula en **AES-256-GCM** con vector IV aleatorio de 12 bytes y datos autenticados adicionales (**AAD** `v1|syncId|senderDeviceId`).
  * El servidor relay (`ntfy.sh`) únicamente recibe texto cifrado autenticado y el PIN nunca se persiste en disco.
  * Cualquier paquete manipulado, con AAD alterado o cifrado con otro PIN falla de forma segura (`decryptEnvelope` devuelve `null`).
* **Separación de Datos Personales y Repositorio Público**:
  * El código fuente incluye exclusivamente semillas públicas de demostración neutras (`demo_schedule.json`, `demo_body_progress.json`, `demo_nutrition.json`, `demo_exams.json`, `demo_vault.json`, `demo_finance.json`), un esquema documentado (`docs/schedule.example.json`) y credenciales vacías por defecto.
  * Los ficheros personales (`local-config/assets/schedule.json`, `body_progress.json`, `nutrition_seed.json`, `exams.json`, `vault.json`, `finance.json`), `local.properties`, `.env`, keystores `.jks`/`.keystore` y `.apk` están excluidos explícitamente mediante `.gitignore`.

---

## Configuración Opcional en Local

### 1. Datos personales sin exposición en Git
Para compilar un APK con tus propios datos locales sin subirlos al repositorio:
1. Toma como plantilla [docs/schedule.example.json](docs/schedule.example.json) y los archivos `app/src/main/assets/demo_*.json`.
2. Coloca tus ficheros personales bajo `local-config/assets/`:
   * `schedule.json`
   * `body_progress.json`
   * `nutrition_seed.json`
   * `exams.json`
   * `vault.json`
   * `finance.json`
3. Gradle monta `local-config/assets` automáticamente cuando el directorio existe en disco; en su ausencia o en CI usa exclusivamente las semillas `demo_*.json`.

### 2. Google Calendar OAuth 2.0 (PKCE) y Gemini Vision
Para inyectar credenciales en compilación local sin versionarlas:
1. Copia [`local.properties.example`](local.properties.example) a `local.properties`.
2. Configura `sdk.dir` y añade según necesites:
   ```properties
   nexus.oauthClientId=TU_CLIENT_ID.apps.googleusercontent.com
   nexus.geminiApiKey=TU_GEMINI_API_KEY
   ```
3. URI de redirección registrada en la app: `dev.quintero.nexus.app:/oauth2redirect`.

---

## Compilación y Pruebas

Requisitos: **JDK 21** y **Android SDK (Compile/Target SDK 36, Min SDK 24)**.

```bash
# Ejecutar batería de tests unitarios (JVM + Robolectric)
./gradlew testDebugUnitTest --no-daemon

# Generar APK Debug lista para instalar
./gradlew assembleDebug --no-daemon
```

La integración continua en [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) ejecuta `testDebugUnitTest` y `assembleDebug` con JDK 21 sobre la configuración pública de demostración en cada push o pull request a `main`.

---

## Licencia

Distribuido bajo licencia MIT. Consulta [`LICENSE`](LICENSE) para más detalles.
