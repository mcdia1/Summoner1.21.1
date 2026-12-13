#!/bin/sh
# Fetch the official launcher on first use. Never run an unverified download.
set -eu
cd "$(dirname "$0")"
expected=423cb469ccc0ecc31f0e4e1c309976198ccb734cdcbb7029d4bda0f18f57e8d9
url=https://raw.githubusercontent.com/gradle/gradle/v9.2.1/gradle/wrapper/gradle-wrapper.jar

verify_wrapper() {
    if command -v sha256sum >/dev/null 2>&1; then
        digest=$(sha256sum "$1")
    else
        digest=$(shasum -a 256 "$1")
    fi
    if [ "${digest%% *}" != "$expected" ]; then
        echo "Gradle wrapper SHA-256 mismatch in $1" >&2
        exit 1
    fi
}

if [ -f gradle-wrapper.jar ]; then
    verify_wrapper gradle-wrapper.jar
else
    temp=$(mktemp gradle-wrapper.tmp.XXXXXXXX)
    trap 'rm -f "$temp"' EXIT
    curl --fail --silent --show-error --location --proto '=https' --max-time 60 --output "$temp" "$url"
    verify_wrapper "$temp"
    mv "$temp" gradle-wrapper.jar
fi
