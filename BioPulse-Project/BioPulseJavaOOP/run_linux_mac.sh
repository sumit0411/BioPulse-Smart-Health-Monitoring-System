#!/bin/bash
# Usage: ./run_linux_mac.sh [--console | --benchmark | --test]
cd "$(dirname "$0")"
mkdir -p bin
javac -d bin $(find src -name "*.java") || { echo "Compilation failed - is the JDK (javac) installed?"; exit 1; }
if [ "$1" == "--test" ]; then java -cp bin tests.BioPulseTests; else java -cp bin ui.BioPulseApp "$@"; fi
