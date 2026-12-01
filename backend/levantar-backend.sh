#!/usr/bin/env bash
# VisionSync Backend - Arranque (Linux/macOS)
# Uso: ./levantar-backend.sh

set -euo pipefail

# Colores
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo "=========================================="
echo "  VisionSync Backend - Arranque"
echo "=========================================="
echo

# [1/4] Verificar Java 17
echo -e "[1/4] Verificando Java 17..."
if ! command -v java &> /dev/null; then
    echo -e "${RED}ERROR: Java no está instalado o no está en el PATH.${NC}"
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | head -n1 | sed -E 's/.*version "([^"]+)".*/\1/')
JAVA_MAJOR=$(echo "$JAVA_VERSION" | cut -d. -f1)
# Manejar versiones 1.8, 11, 17, 21, etc.
if [[ "$JAVA_MAJOR" == "1" ]]; then
    JAVA_MAJOR=$(echo "$JAVA_VERSION" | cut -d. -f2)
fi

if [[ "$JAVA_MAJOR" -ne 17 ]]; then
    echo -e "${RED}ERROR: Se requiere Java 17. Detectado: $JAVA_VERSION${NC}"
    echo "Instala JDK 17 y asegúrate de que 'java' apunte a él (update-alternatives, SDKMAN, etc.)."
    exit 1
fi
echo -e "       ${GREEN}OK${NC} - Java 17 detectado ($JAVA_VERSION)."

# [2/4] Verificar mvnw
echo -e "[2/4] Verificando Maven Wrapper..."
if [[ ! -f "./mvnw" ]]; then
    echo -e "${RED}ERROR: No se encuentra ./mvnw en el directorio actual.${NC}"
    echo "Ejecuta este script desde la carpeta backend/"
    exit 1
fi
chmod +x ./mvnw
echo -e "       ${GREEN}OK${NC} - mvnw encontrado."

# [3/4] Definir JWT_SECRET si no existe
echo -e "[3/4] Configurando JWT_SECRET..."
if [[ -z "${JWT_SECRET:-}" ]]; then
    export JWT_SECRET="ZGV2LXZpc2lvbnN5bmMtc2VjcmV0by1sYXJnby1wYXJhLWRlc2Fycm9sbG8tMTIzNDU2Nzg5MA=="
    echo -e "       ${YELLOW}JWT_SECRET no definido, usando valor por defecto (solo desarrollo).${NC}"
else
    echo -e "       ${GREEN}OK${NC} - JWT_SECRET ya definido en el entorno."
fi

# [4/4] Arrancar
echo -e "[4/4] Iniciando Spring Boot..."
echo
echo "=========================================="
echo -e "  Backend corriendo en ${GREEN}http://localhost:8080${NC}"
echo -e "  Swagger UI: ${GREEN}http://localhost:8080/swagger-ui.html${NC}"
echo -e "  H2 Console: ${GREEN}http://localhost:8080/h2-console${NC}"
echo -e "  Presiona ${YELLOW}Ctrl+C${NC} para detener"
echo "=========================================="
echo

./mvnw spring-boot:run

echo
echo "Backend detenido."