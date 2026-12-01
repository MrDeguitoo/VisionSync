# Cómo probar VisionSync (guía rápida)

## Opción A · Instalar la APK en un teléfono Android (la más fácil)

La APK firmada (v2 · 1.1.0, Modo Demostración completo) está en [`releases/VisionSync-v2-release.apk`](../releases/VisionSync-v2-release.apk).

1. Descarga el archivo desde GitHub (botón **Download raw file**) y pásalo al teléfono (WhatsApp, Drive, cable USB).
2. En el teléfono, abre el archivo. Si Android lo pide, permite **instalar apps de origen desconocido** para ese navegador o gestor de archivos.
3. Abre **VisionSync** e inicia sesión con un usuario de prueba (ver el README).

Por cable USB, con depuración USB activada:

```powershell
adb install -r releases\VisionSync-v2-release.apk
```

## Opción B · Ejecutar desde Android Studio

1. `git clone https://github.com/MrDeguitoo/VisionSync.git` y `git checkout feature/calidad-firma-docs`.
2. Abrir la carpeta en Android Studio y esperar a que termine **Gradle Sync**. Requiere JDK 17 o superior; sirve el JBR incluido en Android Studio.
3. Elegir un emulador o teléfono y pulsar **Run**.

## Opción C · Probar desde la terminal (PowerShell)

Desde la raíz del proyecto:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat --stop
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest koverVerifyDebug --continue
```

- Resultado esperado: `BUILD SUCCESSFUL`, con cobertura de líneas ≥ 80 % (actual: ~93 %).
- Reporte de cobertura: `.\gradlew.bat koverHtmlReportDebug` y abrir `app\build\reports\kover\htmlDebug\index.html`.
- Si sale un error de bloqueo de caché (`Timeout waiting to lock ...`), cerrar los Gradle en ejecución con `.\gradlew.bat --stop` y repetir. Conviene no lanzar Gradle mientras Android Studio sincroniza.

## Generar tu propia APK release firmada

La llave (`.jks`) y `keystore.properties` **no están en el repositorio**. Pídele la llave al responsable del equipo, o crea una propia:

1. `keytool -genkeypair -v -keystore visionsync-release.jks -alias visionsync -keyalg RSA -keysize 2048 -validity 10000`
2. Copia `keystore.properties.example` a `keystore.properties` y completa las contraseñas.
3. `.\gradlew.bat assembleRelease`; la APK queda en `app\build\outputs\apk\release\`.
