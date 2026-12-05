#!/bin/sh
# Compiles the simulator against the mod's built classes. It is not part of the mod's build and not in its jar.
#   MOD_CLASSES  the mod's compiled classes (default: ../../build/classes/java/main, after `gradlew compileJava`)
#   GSON, ANNOT  the Gson and JetBrains annotations jars (default: the newest in the Gradle cache)
set -e
cd "$(dirname "$0")"
MOD_CLASSES="${MOD_CLASSES:-../../build/classes/java/main}"
GSON="${GSON:-$(find "$HOME/.gradle" -name 'gson-2*.jar' ! -name '*sources*' 2>/dev/null | sort | tail -1)}"
ANNOT="${ANNOT:-$(find "$HOME/.gradle" -name 'annotations-2*.jar' -path '*jetbrains*' ! -name '*sources*' 2>/dev/null | sort | tail -1)}"
[ -d "$MOD_CLASSES/local/maidbrain/routine" ] || { echo "no mod classes at $MOD_CLASSES (run gradlew compileJava, or set MOD_CLASSES)"; exit 1; }
[ -f "$GSON" ] && [ -f "$ANNOT" ] || { echo "set GSON and ANNOT to the two jars"; exit 1; }
mkdir -p out
javac -nowarn -d out -cp "$MOD_CLASSES:$GSON:$ANNOT" src/local/maidbrain/sim/*.java
echo "$MOD_CLASSES:$GSON:$ANNOT:$(pwd)/out" > out/classpath.txt
echo "built: java -cp \"\$(cat $(pwd)/out/classpath.txt)\" local.maidbrain.sim.Main JOB.json OUT.jsonl"
