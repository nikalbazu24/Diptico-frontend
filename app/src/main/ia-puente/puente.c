/*
 * Puente vacío de la IA local (ver app/build.gradle.kts, «Motor de la IA local»).
 * MediaPipe pide System.loadLibrary("llm_inference_engine_jni") al empezar; el motor de verdad (12,8 MB) no viene en
 * el APK: se baja junto con el modelo y Díptico lo carga antes con System.load (estado/IALocal.kt). Este archivo solo
 * existe para que ese loadLibrary encuentre algo con ese nombre. No tiene código.
 * Armado con:
 *   clang --target=aarch64-linux-android29 -fPIC -shared -nostdlib -O2 -Wl,-soname,libdiptico_ia_puente.so \
 *     -Wl,-z,max-page-size=16384 -Wl,--hash-style=both -Wl,--build-id=none -o libllm_inference_engine_jni.so puente.c
 */
const char diptico_ia_puente[] = "diptico-ia-puente";
