#!/usr/bin/env bash
set -e
cd "$(dirname "$0")/plugin"
mvn -q package
echo "Built: plugin/target/UniversalPresence-1.0.0.jar"
