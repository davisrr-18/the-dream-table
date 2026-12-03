#!/bin/bash
# Merge every Java source of the three lines into the single tree (active 1.21.1).
HERE="$(cd "$(dirname "$0")" && pwd)"
R="/home/davisr/Programming/Projetos/The Dream Table/.worktrees"
A="$R/w1-1.20.1"; B="$R/single"; C="$R/w1-1.21.11"
EMPTY="$(mktemp)"; : > "$EMPTY"
cd "$B"
{ (cd "$A"; git ls-files '*.java'); (cd "$B"; git ls-files '*.java'); (cd "$C"; git ls-files '*.java'); } | sort -u > "$EMPTY.list"
fail=0; n=0; changed=0
while read -r f; do
  pick() { if [ -f "$1/$f" ]; then echo "$1/$f"; elif [[ "$f" == neoforge/* && "$1" == "$A" ]]; then echo -; else echo "$EMPTY"; fi; }
  fa=$(pick "$A"); fb=$(pick "$B"); fc=$(pick "$C")
  mkdir -p "$(dirname "$B/$f")"
  out=$(python3 -I "$HERE/scmerge.py" "$fa" "$fb" "$fc" "$B/$f.merged" 2>&1) || { echo "$out"; fail=$((fail+1)); continue; }
  mv "$B/$f.merged" "$B/$f"; n=$((n+1))
done < "$EMPTY.list"
echo "merged $n files, $fail failures"
