@echo off
chcp 65001 >nul
title VisionSync Backend

echo ==========================================
echo   VisionSync Backend - Arranque
echo ==========================================
echo.

REM Verificar Java 17
echo [1/4] Verificando Java 17...
java -version 2>&1 | findstr /R /C:"17\." >nul
if errorlevel 1 (
    echo.
    echo ERROR: No se detecto Java 17.
    echo Instala JDK 17 y asegurate de que 'java' este en el PATH.
    echo.
    pause
    exit /b 1
)
echo       OK - Java 17 detectado.

REM Verificar mvnw
echo [2/4] Verificando Maven Wrapper...
if not exist "mvnw.cmd" (
    echo.
    echo ERROR: No se encuentra mvnw.cmd en el directorio actual.
    echo Ejecuta este script desde la carpeta backend/
    echo.
    pause
    exit /b 1
)
echo       OK - mvnw.cmd encontrado.

REM Definir JWT_SECRET si no existe
echo [3/4] Configurando JWT_SECRET...
if not defined JWT_SECRET (
    set JWT_SECRET=ZGV2LXZpc2lvbnN5bmMtc2VjcmV0by1sYXJnby1wYXJhLWRlc2Fycm9sbG8tMTIzNDU2Nzg5MA==
    echo       JWT_SECRET no definido, usando valor por defecto (solo desarrollo).
) else (
    echo       JWT_SECRET ya definido en el entorno.
)

REM Arrancar
echo [4/4] Iniciando Spring Boot...
echo.
echo ==========================================
echo   Backend corriendo en http://localhost:8080
echo   Swagger UI: http://localhost:8080/swagger-ui.html
echo   H2 Console: http://localhost:8080/h2-console
echo   Presiona Ctrl+C para detener
echo ==========================================
echo.

call mvnw.cmd spring-boot:run

echo.
echo Backend detenido.
pause