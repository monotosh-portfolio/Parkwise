#!/bin/sh
set -e
cd "$(dirname "$0")"
echo "Starting PARKWISE on http://localhost:${PORT:-8080} ..."
mvn spring-boot:run
