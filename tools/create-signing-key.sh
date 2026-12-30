#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
# Creates the release key with a random password and enters it in ~/.gradle/gradle.properties.
# The password is never shown. Refuses to touch an existing key or password.
set -euo pipefail
umask 077
store="${1:-$HOME/Keys/android/neunerlei-release.p12}"
props="$HOME/.gradle/gradle.properties"

[ ! -e "$store" ] || { echo "Already there, nothing changed: $store" >&2; exit 1; }
if grep -qE '^NEUNERLEI_(STORE|KEY)_PASSWORD=.' "$props" 2>/dev/null; then
    echo "A password is already set in $props, nothing changed." >&2; exit 1
fi
mkdir -p "$(dirname "$store")" "$(dirname "$props")"; touch "$props"

PW="$(python3 -c 'import secrets, string; print("".join(secrets.choice(string.ascii_letters + string.digits) for _ in range(32)))')"
export PW
keytool -genkeypair -storetype PKCS12 -keystore "$store" -alias neunerlei -keyalg RSA -keysize 4096 \
    -validity 10000 -dname "CN=Christoph Langner" -storepass:env PW -keypass:env PW 2>/dev/null

new="$(mktemp "$props.XXXXXX")"
grep -vE '^(NEUNERLEI_(STORE|KEY)_|# Neunerlei: )' "$props" > "$new" || true
{
    echo "# Neunerlei: release signing"
    echo "NEUNERLEI_STORE_FILE=$store"
    echo "NEUNERLEI_STORE_PASSWORD=$PW"
    echo "NEUNERLEI_KEY_ALIAS=neunerlei"
    echo "NEUNERLEI_KEY_PASSWORD=$PW"
} >> "$new"
mv "$new" "$props"

echo "Key created: $store"
keytool -list -v -keystore "$store" -storepass:env PW 2>/dev/null | grep -m1 'SHA256:' | sed 's/^[[:space:]]*/Certificate /'
echo "Entered in $props. Back up both files."
