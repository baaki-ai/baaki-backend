#!/usr/bin/env bash
# Creates the local Spanner instance, database and tables in the emulator.
# The emulator keeps data in memory, so run this after every restart.
set -euo pipefail

# Point gcloud at the emulator for this script only, without changing your gcloud settings.
export CLOUDSDK_API_ENDPOINT_OVERRIDES_SPANNER=http://localhost:9020/
export CLOUDSDK_AUTH_DISABLE_CREDENTIALS=true
export CLOUDSDK_CORE_PROJECT=baaki-local

gcloud spanner instances create baaki-local \
  --config=emulator-config --description="Local emulator" --nodes=1

gcloud spanner databases create baaki \
  --instance=baaki-local --ddl-file=db/schema.sql

echo "Local database ready."
