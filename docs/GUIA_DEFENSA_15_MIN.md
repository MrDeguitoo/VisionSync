# Guía Cronometrada para la Defensa Individual (15 minutos · 80% EFT)

Esta guía sigue exactamente la pauta oficial **`EFT_OftApp_Presentacion_Estudiante.pdf`** para presentar desde tu teléfono Android físico con la APK release firmada.

---

## Preparación previa antes de entrar (2 min antes)

1. **Teléfono físico:** tener instalada `VisionSync-1.0.0-release.apk`, batería cargada, modo avión probado y cable/proyección (`scrcpy` o visor del laboratorio) funcionando.
2. **Backend y Swagger activos en el PC (opcional si hay red local, obligatorio para mostrar Swagger):**
   ```powershell
   cd backend
   .\levantar-backend.bat
   ```
   Abrir en el navegador `http://localhost:8080/swagger-ui.html`.
3. **Android Studio abierto** en la raíz del proyecto con reporte Kover listo en `app/build/reports/kover/htmlDebug/index.html`.

---

## Secuencia oficial de los 15 minutos

### 1. APK y contexto (1 min)
- Abrir **VisionSync** desde el ícono del teléfono físico (no emulador).
- Señalar en la tarjeta celeste superior la versión visible: **`v1.0.0 (2)`**.
- Explicar en 2 frases: *«VisionSync centraliza el registro, validación médica y consulta accesible de exámenes oftalmológicos simulados para pacientes con baja visión, evitando pérdida de informes y traslados innecesarios.»*

### 2. Flujo principal y 4 roles (3 min)
- Mostrar en Login los enlaces **Crear cuenta** y **Recuperar clave** (entrar 5 segundos a *Crear cuenta*, pulsar *Registrar Cuenta* en blanco para demostrar **validación desacoplada con íconos y mensajes de error** y volver).
- Tocar el chip **Tecnólogo** → *Iniciar Sesión* → mostrar panel y formulario de *Registrar Nuevo Examen* (selector nativo de documentos SAF) y botón *Pacientes FHIR* (API externa).
- Cerrar sesión → tocar **Médico** → *Iniciar Sesión* → mostrar **Historial / Buscador** con búsqueda en tiempo real y filtros por tipo (`combine` de `StateFlow`).
- Tocar **Perfil** en la barra superior para evidenciar edición de perfil y cambio de contraseña.

### 3. Accesibilidad visual y diseño (2 min)
- En la barra superior permanente:
  - Tocar **`A+`** dos veces (`100% → 120%`) y **`A−`** para demostrar escalado de fuente sin texto cortado, multiplicado sobre `LocalDensity.current.fontScale` del sistema.
  - Tocar el ícono **Modo Noche / Modo Día** (`☾ / ☀`) para mostrar la **paleta sobria en escala azul**: en modo día **texto blanco puro sobre fondo celeste clínico (`#0277BD`, contraste WCAG AA ≥ 4.8:1)** y en modo noche fondo azul marino profundo (`#08121E`) con alto contraste luminoso (`17.4:1`).
- Activar **TalkBack** brevemente y tocar un campo o tarjeta para mostrar encabezados (`heading()`), `contentDescription` y anuncios automáticos (`liveRegion`).

### 4. Informes polimórficos y notificaciones (1 min)
- Como **Médico**, abrir un examen **Pendiente** (*Campimetría*) → señalar la tarjeta **Informe Clínico** generada polimórficamente por `sealed class Informe` (`resumenAccesible()`).
- Escribir una observación clínica y pulsar **Autorizar y Notificar Resultado** → bajar la cortina de Android, mostrar la **notificación local real** y tocarla para demostrar que redirige al detalle.
- (Opcional rápido) Entrar como **Paciente** para mostrar que solo ve exámenes **Autorizados** (regla de seguridad clínica).

### 5. Arquitectura y POO (2 min)
- Mostrar en Android Studio los paquetes `ui/screens` → `viewmodel` → `repository` → `data` (Room) y `network` (Retrofit).
- Mostrar `model/Informe.kt` (herencia + polimorfismo `resumenAccesible()`) y `exception/AppException.kt` (jerarquía de excepciones específicas `SinConexion`, `NoAutorizado`, `Validacion`, `Servidor` convertidas con `Throwable.aAppException()`).

### 6. Backend Spring Boot y Swagger (2 min)
- Mostrar en `backend/` las capas `model/entity`, `repository`, `service`, `controller` y `GlobalExceptionHandler`.
- En Swagger (`http://localhost:8080/swagger-ui.html`), ejecutar `GET /api/tipos-informe` o `GET /api/examenes` en vivo.

### 7. Room offline y API externa (1 min)
- Explicar `ExamenRepository`: la UI observa únicamente `Flow` de Room (`syncState = PENDIENTE | SINCRONIZADO | ERROR`), mientras `ConnectivityManager` (`EstadoConexion`) detecta red en tiempo real.
- Diferenciar el microservicio propio (`VisionSyncApi` con JWT) de la API pública externa (`FhirApi` contra HAPI FHIR R4 sin mezclar tablas locales).

### 8. Pruebas unitarias, UI Tests y cobertura (2 min)
- Ejecutar en vivo una prueba unitaria en Android Studio (recomendada: `LoginViewModelTest` o `AccesibilidadCuentaViewModelTest`): explicar **Dado** (mocks con MockK), **Cuando** (acción en ViewModel) y **Entonces** (`assertEquals` / `coVerify`).
- Mostrar el reporte Kover (`app/build/reports/kover/htmlDebug/index.html`) con **> 83% de cobertura** en `viewmodel` y `repository` (superando el 80% exigido) y mostrar `FlujosCriticosUiTest.kt` (Compose UI Tests).

### 9. Firma de APK y colaboración (1 min)
- Mostrar en `app/build.gradle.kts` el bloque `signingConfigs.create("release")` que lee `keystore.properties` o variables de entorno **sin exponer nunca el `.jks` ni contraseñas** (ignorados en `.gitignore`).
- Explicar `keytool` → `assembleRelease` → `apksigner verify` (esquema v2) y `versionName = "1.0.0"`, `versionCode = 2`.
- Mostrar commits en GitHub y tablero Trello.

---

## Chuleta para la Modificación en Vivo (10% de la nota)

- **Agregar validación a un formulario:** ir a `CuentaViewModel.kt` o `RegistroExamenViewModel.kt`, añadir la condición en la función de validación y mostrar el error reflejado automáticamente por `StateFlow` en `supportingText`.
- **Agregar un componente visual o etiqueta accesible:** en `LoginScreen.kt` o `DashPacienteScreen.kt`, añadir un `OutlinedCard` o ajustar `Modifier.semantics { contentDescription = "..." }`.
- **Ajustar persistencia / filtro:** en `ExamenViewModel.kt` o `ExamenDao.kt`, agregar un criterio de búsqueda en el `combine` o `@Query`.
