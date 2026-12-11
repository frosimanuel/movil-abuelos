#!/usr/bin/env bash
# Runs CardNumberRules on a plain JVM (payment-card detection, no Android).
set -euo pipefail
cd "$(dirname "$0")/.."
BREW="$(brew --prefix 2>/dev/null || echo /opt/homebrew)"
if [ -d "$BREW/opt/openjdk/libexec/openjdk.jdk/Contents/Home" ]; then
  export JAVA_HOME="$BREW/opt/openjdk/libexec/openjdk.jdk/Contents/Home"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
SRC="src/org/abueloos/os"
OUT="build/card-rules-selftest"
rm -rf "$OUT" && mkdir -p "$OUT"
javac -encoding UTF-8 --release 11 -d "$OUT" \
  "$SRC/CardNumberRules.java" tools/CardRulesSelfTest.java
java -cp "$OUT" org.abueloos.os.CardRulesSelfTest
