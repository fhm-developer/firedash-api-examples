#!/usr/bin/env bash
# Every fire hydrant inside a rectangle, such as the visible part of a map.
#
#   ./area.sh [minLng,minLat,maxLng,maxLat]

cd "$(dirname "$0")" || exit 1
source ./_key.sh

curl --silent --show-error --get "$FIREDASH_API_URL/hydrants" \
  --header "fd-api-key: $FIREDASH_API_KEY" \
  --data-urlencode "bbox=${1:--94.39,32.53,-94.35,32.56}" \
  --write-out '\nHTTP %{http_code}\n'
