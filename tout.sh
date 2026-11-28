#!/usr/bin/env bash
cd "$(dirname "$0")"
chmod +x generer.sh
ls prompts/*.txt | grep -v _ADN | xargs -n1 basename | sed 's/\.txt$//' | while read ID; do
  [[ -f "out/$ID.png" ]] || echo "$ID"
done | xargs -P 3 -I{} ./generer.sh {}
echo "TERMINE" >> logs/etat.txt
