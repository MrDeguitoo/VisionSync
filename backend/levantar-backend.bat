@echo off
setlocal
cd /d "%~dp0"
echo ========================================
echo   VisionSync Backend - Arranque
echo ========================================

echo [1/4] Verificando Java 17
java -version 2>&1 | findstr /C:"17.0" >nul
if errorlevel 1 goto nojava
echo       OK Java 17 detectado

echo [2/4] Verificando Maven Wrapper
if not exist mvnw.cmd goto nomvnw
echo       OK mvnw.cmd encontrado

echo [3/4] Configurando JWT_SECRET
if defined JWT_SECRET goto secretok
set "JWT_SECRET=ZGV2LXZpc2lvbnN5bmMtc2VjcmV0by1sYXJnby1wYXJhLWRlc2Fycm9sbG8tMTIzNDU2Nzg5MA=="
echo       JWT_SECRET no definido, usando el respaldo de desarrollo
goto secretdone
:secretok
echo       OK JWT_SECRET definido
:secretdone

echo [4/4] Tu IP en la red para el telefono:
ipconfig | findstr /C:"IPv4"
echo       Swagger: http://IP:8080/swagger-ui.html
echo.
call mvnw.cmd spring-boot:run
pause
exit /b 0

:nojava
echo ERROR: se necesita Java 17. Configura JAVA_HOME con el JDK 17.
pause
exit /b 1

:nomvnw
echo ERROR: no se encuentra mvnw.cmd junto a este script.
pause
exit /b 1
