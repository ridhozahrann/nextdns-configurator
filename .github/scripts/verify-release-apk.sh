#!/usr/bin/env bash
set -euo pipefail

apk=${1:?APK path is required}
apksigner=$(find "${ANDROID_HOME:?}/build-tools" -mindepth 2 -maxdepth 2 -type f -name apksigner | sort -V | tail -n 1)
if [ -z "$apksigner" ]; then
  echo '::error::Android build-tools apksigner is required to verify a release APK.'
  exit 1
fi

certificates=$("$apksigner" verify --print-certs "$apk")
if ! grep -Eq '^Signer #[0-9]+ certificate DN: ' <<< "$certificates"; then
  echo '::error::No signing certificate found in the APK.'
  exit 1
fi
if grep -Eiq '^Signer #[0-9]+ certificate DN: (.*, *)?CN=Android Debug(,|$)' <<< "$certificates"; then
  echo '::error::An APK signed with an Android debug certificate cannot be published.'
  exit 1
fi
