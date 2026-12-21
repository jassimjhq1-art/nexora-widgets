#!/usr/bin/env bash
set -euo pipefail
BASE=https://raw.githubusercontent.com/google/fonts/ba5b6e57f9ba58c967fbe54dafb5eaa12fcc77c9/ofl
mkdir -p app/src/main/res/font app/src/main/assets/font_licenses
curl --fail --silent --show-error --location --retry 3 "$BASE/cairo/Cairo%5Bslnt%2Cwght%5D.ttf" -o app/src/main/res/font/cairo.ttf
curl --fail --silent --show-error --location --retry 3 "$BASE/cairo/OFL.txt" -o app/src/main/assets/font_licenses/cairo.txt
curl --fail --silent --show-error --location --retry 3 "$BASE/notokufiarabic/NotoKufiArabic%5Bwght%5D.ttf" -o app/src/main/res/font/kufi.ttf
curl --fail --silent --show-error --location --retry 3 "$BASE/notokufiarabic/OFL.txt" -o app/src/main/assets/font_licenses/kufi.txt
curl --fail --silent --show-error --location --retry 3 "$BASE/notonaskharabic/NotoNaskhArabic%5Bwght%5D.ttf" -o app/src/main/res/font/naskh.ttf
curl --fail --silent --show-error --location --retry 3 "$BASE/notonaskharabic/OFL.txt" -o app/src/main/assets/font_licenses/naskh.txt
