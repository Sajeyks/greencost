#!/usr/bin/env bash
# Creates GreenCost's release signing key and loads it into the repo's GitHub Actions secrets.
#
# Passwords are typed by you, here, and never written to disk or shown. Needs: keytool (comes with
# the JDK / Android Studio). Optional: the GitHub CLI (`brew install gh && gh auth login`); without
# it the script prints exactly what to paste into GitHub instead.
#
# Usage: scripts/setup-signing.sh [path/to/greencost.jks]
set -euo pipefail

REPO="Sajeyks/greencost"
ALIAS="greencost"
KEYSTORE="${1:-$HOME/greencost-release.jks}"

command -v keytool >/dev/null || {
  # Android Studio's bundled JDK, if keytool isn't on PATH.
  JBR="/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin"
  [ -x "$JBR/keytool" ] && PATH="$JBR:$PATH" || { echo "keytool not found. Install a JDK 17+." >&2; exit 1; }
}

if [ -e "$KEYSTORE" ]; then
  echo "Using the existing key at $KEYSTORE"
else
  echo "Creating a new release key at $KEYSTORE"
  echo "Choose a strong password (at least 6 characters). Save it in your password manager NOW."
  read -rsp "Key password: " PW; echo
  read -rsp "Same again:   " PW2; echo
  [ "$PW" = "$PW2" ] || { echo "Passwords differ." >&2; exit 1; }
  keytool -genkeypair -keystore "$KEYSTORE" -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 36500 \
    -storepass "$PW" -keypass "$PW" -dname "CN=GreenCost, O=GreenCost" >/dev/null
  chmod 600 "$KEYSTORE"
  echo "Created."
fi

[ -n "${PW:-}" ] || { read -rsp "Key password for $KEYSTORE: " PW; echo; }
keytool -list -keystore "$KEYSTORE" -storepass "$PW" -alias "$ALIAS" >/dev/null || { echo "Wrong password or alias." >&2; exit 1; }

echo
echo "Signing certificate SHA-256 (the app checks updates against this):"
keytool -list -v -keystore "$KEYSTORE" -storepass "$PW" -alias "$ALIAS" | grep -m1 "SHA256:" | sed 's/^[[:space:]]*//'
echo

if command -v gh >/dev/null && gh auth status >/dev/null 2>&1; then
  base64 < "$KEYSTORE" | tr -d '\n' | gh secret set GREENCOST_KEYSTORE_BASE64 -R "$REPO"
  printf '%s' "$PW"    | gh secret set GREENCOST_KEYSTORE_PASSWORD -R "$REPO"
  printf '%s' "$PW"    | gh secret set GREENCOST_KEY_PASSWORD -R "$REPO"
  printf '%s' "$ALIAS" | gh secret set GREENCOST_KEY_ALIAS -R "$REPO"
  echo "All four secrets are set on $REPO."
else
  B64="$(mktemp -t greencost-b64)"
  base64 < "$KEYSTORE" | tr -d '\n' > "$B64"
  echo "GitHub CLI not available. Add these at https://github.com/$REPO/settings/secrets/actions (New repository secret):"
  echo "  GREENCOST_KEYSTORE_BASE64   = contents of $B64 (copied to your clipboard now)"
  echo "  GREENCOST_KEYSTORE_PASSWORD = your key password"
  echo "  GREENCOST_KEY_PASSWORD      = your key password (the same one)"
  echo "  GREENCOST_KEY_ALIAS         = $ALIAS"
  command -v pbcopy >/dev/null && pbcopy < "$B64"
  echo "Delete $B64 when you're done: rm \"$B64\""
fi

echo
echo "BACK UP NOW: copy $KEYSTORE and the password into your password manager (as an attachment),"
echo "plus one offline copy (USB or encrypted drive). GitHub secrets cannot be read back."
