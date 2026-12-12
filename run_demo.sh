#!/usr/bin/env bash
# Build the framework + demo, then run the SHAvaBook demo server.
# Run from the demo/ directory so views/, public/ and shava.db resolve there.
set -e
mvn -q install
cd demo
mvn -q compile exec:java
