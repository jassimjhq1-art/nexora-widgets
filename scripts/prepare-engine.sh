#!/usr/bin/env bash
set -euo pipefail
version=2026.12.12
base="https://github.com/yt-dlp/yt-dlp/releases/download/$version"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
curl --fail --silent --show-error --location --retry 3 "$base/yt-dlp" -o "$tmp/yt-dlp"
curl --fail --silent --show-error --location --retry 3 "$base/SHA2-256SUMS" -o "$tmp/SHA2-256SUMS"
(cd "$tmp" && awk '$2=="yt-dlp" || $2=="*yt-dlp" {print}' SHA2-256SUMS > engine.sha256 && test -s engine.sha256 && sha256sum -c engine.sha256)
mkdir -p app/src/main/assets/engine
cp "$tmp/yt-dlp" app/src/main/assets/engine/yt-dlp
