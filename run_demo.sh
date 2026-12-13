#!/usr/bin/env bash
# Builds the framework + demo modules and runs the SHAvaBook demo server.
# Serves on http://localhost:3000 from the shavabook/ directory so views/,
# public/ and shava.db resolve there. Ctrl+C stops the server.

set -euo pipefail
cd "$(dirname "$0")"

if ! command -v java > /dev/null || ! command -v mvn > /dev/null; then
    echo "Java 21+ and Maven are required."
    exit 1
fi

# free port 3000 if a previous run is still holding it
if command -v fuser > /dev/null 2>&1; then
    fuser -k 3000/tcp 2>/dev/null || true
    sleep 1
fi

echo "Building framework + demo..."
mvn -q install

echo "Starting SHAvaBook on http://localhost:3000 (Ctrl+C to stop)"
echo "Demo users: omar / password123, george / password123"
cd shavabook
exec mvn -q exec:java
