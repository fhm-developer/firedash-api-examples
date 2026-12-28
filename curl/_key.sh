# Loads your API key from the environment, or from .env in the top folder.

if [ -z "$FIREDASH_API_KEY" ] && [ -f ../.env ]; then
  FIREDASH_API_KEY=$(sed -n 's/^FIREDASH_API_KEY=//p' ../.env | tr -d "\r\"' ")
fi
FIREDASH_API_URL=${FIREDASH_API_URL:-https://api.firedash.us/v3}

if [ -z "$FIREDASH_API_KEY" ]; then
  echo "No API key found." >&2
  echo "1. Create a developer account: https://developer.firedash.us/hub/register.php" >&2
  echo "2. Create an application to get a key: https://developer.firedash.us/hub/?page=apps" >&2
  echo "3. Copy .env.example to .env and paste the key in." >&2
  exit 1
fi
