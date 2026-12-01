#!/usr/bin/env bash
# Test logic thuần Java của Monika (không cần Android/Gradle).
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
javac -d "$out" TMessagesProj/src/main/java/org/telegram/monika/Classifier.java monika/tests/ClassifierTest.java
java -cp "$out" ClassifierTest
