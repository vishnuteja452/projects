#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR_FILE="${SCRIPT_DIR}/target/droplink-1.0.0.jar"

if [[ ! -f "${JAR_FILE}" ]]; then
    echo "Packaged JAR not found at ${JAR_FILE}. Building with Maven..."
    mvn clean package -DskipTests
fi

echo "Launching DropLink..."
exec java -jar "${JAR_FILE}"
