# Recursos descargables de Díptico

Archivos que la app baja solo si la persona los pide (no van dentro del APK):

- `musica/`: las partes b, c y p (y las versiones de noche) de la música viva. La app trae solo la parte «a» de día de
  cada canción; con «Ajustes › Música › Música completa» baja el resto desde aquí (`audio/MusicaCompleta.kt`).
  Si cambias o agregas canciones, actualiza también `Musica.pistas`.
- `motor-ia/`: el motor de la IA local de DIPPO (MediaPipe LLM Inference, licencia Apache 2.0, de Google), sacado tal
  cual del APK 2.1.1. Desde la 2.2 no va dentro del APK (pesaba 12,8 MB): se baja junto con el modelo en
  «Menú › DIPPO › IA local» (`estado/MotorIA.kt`). El nombre lleva la versión de MediaPipe: si se cambia
  `tasks-genai` en `app/build.gradle.kts`, hay que poner aquí el motor de esa versión (Gradle avisa si falta).
