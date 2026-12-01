# Evidencia de Calidad, Cobertura y Firma Digital (EFT)

- **Versión de aplicación:** `versionName = "1.0.0"`, `versionCode = 2` (`com.duoc.visionsyncc1`).
- **Pruebas unitarias Android (`:app:testDebugUnitTest`):** 56 pruebas ejecutadas y aprobadas (`0` fallos) con JUnit4, MockK y `kotlinx-coroutines-test` bajo estructura *Dado / Cuando / Entonces*.
- **Cobertura de lógica (`:app:koverVerifyDebug`):** **> 83 %** de líneas cubiertas en los paquetes `com.duoc.visionsyncc1.viewmodel` y `com.duoc.visionsyncc1.repository` (supera el mínimo del **80 %** exigido por la pauta oficial del EFT). Reporte HTML generable con `.\gradlew.bat koverHtmlReportDebug` en `app/build/reports/kover/htmlDebug/index.html`.
- **Pruebas funcionales Compose UI (`app/src/androidTest`):**
  - `FlujosCriticosUiTest.kt`: login (validación en vacío y acceso por rol), ajuste de fuente (`A+`/`A−`), cambio de modo día/noche de alto contraste, navegación a registro y recuperación de contraseña, buscador/historial y visualización de perfil con versión.
  - `RegistroExamenScreenTest.kt`: validación de campos obligatorios, validación de RUT chileno y etiquetas semánticas para TalkBack.
- **Pruebas unitarias Backend (`backend/mvnw test`):** 6 pruebas aprobadas en `ExamenServiceTest` (`BUILD SUCCESS`).
- **Verificación de firma digital (`apksigner verify --verbose`):**
  - Esquema verificado: **APK Signature Scheme v2 (`true`)**.
  - Certificado: `CN=VisionSync, OU=Duoc UC, O=Salu Por Eso, C=CL`.
  - Seguridad de secretos: `visionsync-release.jks` y `keystore.properties` permanecen fuera del repositorio (excluidos en `.gitignore`).
