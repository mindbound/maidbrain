#!/bin/bash
# The test world's mods and configs, from the pack: fetch.sh <the instance's minecraft folder> <destination>.
# On the user's PC (the PC shell): tools/testworld/fetch.sh ~/mnt/minecraft ~/mnt/claude-tmp/testworld
#   puts them in C:\Users\astro\claude-tmp\testworld\{mods,config}, from where a workspace stages them into
#   run-testworld/mods and run-testworld/config. In a workspace with the instance at hand, the destination can be
#   run-testworld itself. Writes <destination>/fetched.txt (name, size, md5). Never deletes anything.
set -e
src="$1"; dst="$2"; here="$(cd "$(dirname "$0")" && pwd)"
[ -d "$src/mods" ] || { echo "no mods folder in $src"; exit 1; }
mkdir -p "$dst/mods" "$dst/config"
: > "$dst/fetched.txt"
while read -r pre; do
  case "$pre" in ''|'#'*) continue;; esac
  jar=$(ls -t "$src/mods" | grep -F -- "$pre" | grep '\.jar$' | while read -r j; do case "$j" in "$pre"*) echo "$j";; esac; done | head -1)
  if [ -z "$jar" ]; then echo "MISSING: $pre"; continue; fi
  cp -p "$src/mods/$jar" "$dst/mods/"
  echo "mods/$jar $(stat -c %s "$src/mods/$jar") $(md5sum < "$src/mods/$jar" | cut -c1-32)" >> "$dst/fetched.txt"
done < "$here/mods.txt"
while read -r f; do
  case "$f" in ''|'#'*) continue;; esac
  if [ -f "$src/config/$f" ]; then cp -p "$src/config/$f" "$dst/config/"; echo "config/$f" >> "$dst/fetched.txt"; else echo "MISSING config: $f"; fi
done < "$here/configs.txt"
cat "$dst/fetched.txt"
