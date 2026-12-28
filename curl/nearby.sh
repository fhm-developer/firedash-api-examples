#!/usr/bin/env bash
# Fire hydrants near a point, nearest first.
#
#   ./nearby.sh [latitude] [longitude] [distance in feet, up to 2640]

cd "$(dirname "$0")" || exit 1
source ./_key.sh

curl --silent --show-error --get "$FIREDASH_API_URL/hydrants" \
  --header "fd-api-key: $FIREDASH_API_KEY" \
  --data-urlencode "latitude=${1:-32.546471}" \
  --data-urlencode "longitude=${2:--94.371426}" \
  --data-urlencode "distance=${3:-1000}" \
  --write-out '\nHTTP %{http_code}\n'
