#!/usr/bin/env bash
set -euo pipefail

apk=${1:?APK path is required}
apksigner=$(find "${ANDROID_HOME:?}/build-tools" -mindepth 2 -maxdepth 2 -type f -name apksigner | sort -V | tail -n 1)
if [ -z "$apksigner" ]; then
  echo '::error::Android build-tools apksigner is required to verify a release APK.'
  exit 1
fi

certificates=$("$apksigner" verify --print-certs "$apk")
if ! subjects=$(grep -Ei 'certificate DN:' <<< "$certificates"); then
  printf '%s\n' "$certificates"
  echo '::error::No signing certificate found in the APK.'
  exit 1
fi
if grep -Eiq '[:,][[:space:]]*CN[[:space:]]*=[[:space:]]*Android Debug[[:space:]]*(,|$)' <<< "$subjects"; then
  echo '::error::An APK signed with an Android debug certificate cannot be published.'
  exit 1
fi
