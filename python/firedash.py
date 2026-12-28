"""A small client for the FireDash public API. Standard library only."""
import json
import os
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

API_URL = os.environ.get("FIREDASH_API_URL", "https://api.firedash.us/v3")

HELP = {
    401: "Check the key in .env. Keys are listed at https://developer.firedash.us/hub/?page=apps",
    402: "Your free evaluation has ended or a subscription is needed: "
         "https://developer.firedash.us/hub/?page=subscribe",
}

NO_KEY = """No API key found.
1. Create a developer account: https://developer.firedash.us/hub/register.php
2. Create an application to get a key: https://developer.firedash.us/hub/?page=apps
3. Copy .env.example to .env and paste the key in."""


class FireDashError(Exception):
    def __init__(self, status, message, retry_after=None):
        super().__init__(message)
        self.status = status
        self.retry_after = retry_after  # seconds, on HTTP 429


def api_key():
    """The key from the environment, or from .env in the top folder."""
    key = os.environ.get("FIREDASH_API_KEY", "")
    env_file = Path(__file__).resolve().parent.parent / ".env"
    if not key and env_file.is_file():
        for line in env_file.read_text(encoding="utf-8").splitlines():
            name, _, value = line.partition("=")
            if name.strip() == "FIREDASH_API_KEY":
                key = value.strip().strip("\"'")
    if not key:
        raise FireDashError(401, NO_KEY)
    return key


def search_hydrants(**params):
    """Pass latitude, longitude and distance, or bbox. Returns a list, nearest first."""
    request = urllib.request.Request(
        f"{API_URL}/hydrants?{urllib.parse.urlencode(params)}",
        headers={"fd-api-key": api_key(), "User-Agent": "firedash-api-examples"},
    )
    try:
        with urllib.request.urlopen(request, timeout=30) as reply:
            result = json.load(reply)["response"]  # every reply is wrapped
    except urllib.error.HTTPError as error:
        try:
            message = json.load(error)["response"]["error"]
        except (ValueError, KeyError, TypeError):
            message = f"HTTP {error.code}"
        if error.code in HELP:
            message += "\n" + HELP[error.code]
        raise FireDashError(error.code, message, error.headers.get("Retry-After")) from None
    except urllib.error.URLError as error:
        raise FireDashError(0, f"Could not reach the API: {error.reason}") from None
    return result["hydrants"]
