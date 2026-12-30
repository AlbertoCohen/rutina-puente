# Rutina Puente v6 · Proyecto Android (APK offline)

Empaqueta la versión limpia **v6** (sin video/audio ocultos, sin pantalla completa, con pre-anuncio de voz `2a` y **Días no principales** intacto) junto con dos puentes nativos mínimos para Android:
- **Pantalla fija nativa (`FLAG_KEEP_SCREEN_ON` + `WebView.setKeepScreenOn`)**: mantiene la pantalla encendida mientras corrés la rutina sin depender de HTTPS ni Wake Lock de Chrome.
- **Voz nativa Android (`TextToSpeech` + `UtteranceProgressListener`)**: `android.webkit.WebView` no implementa `window.speechSynthesis`; este puente usa la voz del sistema (`es-AR -> es-ES -> es`) y avisa a JavaScript cuando termina de hablar (`window.__onNativeTTSDone`) para que el nombre del ejercicio no se pise con *"Inhalar / Subir / Bajar"*.
- **100 % sin internet**: no declara permiso `INTERNET` en `AndroidManifest.xml`.

## Cómo compilar el APK sin instalar nada en tu PC (GitHub Actions)

1. Creá un repositorio nuevo en GitHub (público o privado).
2. Descomprimí este ZIP y subí **todos** los archivos y carpetas a la raíz (incluida la carpeta oculta `.github/workflows/build-apk.yml`).
3. Entrá a la pestaña **Actions**, elegí **Compilar APK Rutina Puente v6** y tocá **Run workflow** (si no arrancó solo).
4. Cuando termine, entrá a la ejecución y descargá el artefacto **RutinaPuente-v6-APK**.
5. Descomprimí `app-debug.apk`, pasalo a tu teléfono Android y abrilo **con Skit** (o el instalador de Android).

> **Nota para Samsung Galaxy S25 Ultra (One UI):** si el sistema bloquea la instalación, revisá temporalmente **Ajustes → Seguridad y privacidad → Bloqueador automático** (*Auto Blocker*) y habilitá *Instalar apps desconocidas* para Skit.

## Alternativa: compilar en PC con Android Studio

1. Abrí **Android Studio → Open** y elegí esta carpeta descomprimida.
2. Esperá a que finalice **Gradle Sync**.
3. Menú **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. El instalable queda en `app/build/outputs/apk/debug/app-debug.apk`.

> **Nota:** `pwa/` no se incluye en este paquete porque el pedido actual es un APK offline con `v6`. Si alguna vez querés alojar la versión web en HTTPS, usá `entrenador_rutina_puente_v6_limpio.html` renombrado a `index.html`.
