#!/usr/bin/env bash
# Signs in a pretend Google user and prints their ID token.
# Usage: ./scripts/test-token.sh asha
set -euo pipefail
user="${1:-asha}"

curl -sf -X POST "http://localhost:9099/identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=fake" \
  -H "Content-Type: application/json" -d @- <<EOF | sed -n 's/.*"idToken": *"\([^"]*\)".*/\1/p'
{"postBody":"id_token={\"sub\":\"$user\",\"email\":\"$user@example.com\",\"email_verified\":true,\"name\":\"$user\"}&providerId=google.com","requestUri":"http://localhost","returnSecureToken":true}
EOF
