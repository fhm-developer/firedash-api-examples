# FireDash API examples

Small, working projects that show how to find fire hydrants with the
[FireDash public API](https://developer.firedash.us): location, distance, flow and
whether a hydrant is in service.

> **You need your own API key.** This repo doesn't include one. Create a free
> developer account at **[developer.firedash.us](https://developer.firedash.us/hub/register.php)**
> to get started.

## 1. Get your API key

1. **[Create a developer account](https://developer.firedash.us/hub/register.php)**,
   or [sign in](https://developer.firedash.us/hub/login.php) if you have one.
2. Open **[Applications](https://developer.firedash.us/hub/?page=apps)** and create
   one. Each application gets its own key.
3. Leave the application in development mode while you try things out. Development
   keys are free to evaluate; see [Limits](#limits).

## 2. Add the key

```sh
git clone https://github.com/fhm-developer/firedash-api-examples.git
cd firedash-api-examples
cp .env.example .env
```

Open `.env` and paste your key after `FIREDASH_API_KEY=`. The cURL, Node, Python and
PHP examples all read it.

The web map and the apps each have their own file:

| Example | Copy | To |
| --- | --- | --- |
| Web map | `web-map/config.example.js` | `web-map/config.js` |
| iOS | `ios/Secrets.example.xcconfig` | `ios/Secrets.xcconfig` |
| Android | the line in `android/local.properties.example` | `android/local.properties` |

Git ignores all four files, so your key stays on your computer. Without a working key,
every example shows an error and gets no data.

## 3. Run an example

| Example | Needs | Run |
| --- | --- | --- |
| [cURL](curl) | bash, cURL | `./curl/nearby.sh` |
| [Node.js](node) | Node 20.12+ | `node node/nearby.mjs` |
| [Python](python) | Python 3.8+ | `python3 python/nearby.py` |
| [PHP](php) | PHP 7.2+ with cURL | `php php/nearby.php` |
| [Web map](web-map) | A web browser | Open `web-map/index.html` |
| [iOS](ios) | Xcode 15+ | Open `ios/HydrantFinder.xcodeproj` and run it |
| [Android](android) | Android Studio, JDK 17 | Open the `android` folder and run it |

Every example calls the live FireDash API directly. There is no server to set up, and
the cURL, Node, Python, PHP and web map examples need no packages.

The command-line examples take a latitude, a longitude and a distance in feet:

```sh
node node/nearby.mjs 32.546471 -94.371426 1500
```

## How a request works

Send your key in the `fd-api-key` header:

```sh
curl "https://api.firedash.us/v3/hydrants?latitude=32.546471&longitude=-94.371426&distance=1000" \
  --header "fd-api-key: YOUR_API_KEY"
```

The reply is wrapped in `response`, nearest hydrant first:

```json
{
  "response": {
    "distance": "1000",
    "distance_unit": "ft",
    "hydrants": [
      {
        "hydrantId": "hydrant-48C154A0",
        "latitude": "32.546471",
        "longitude": "-94.371426",
        "distance_in_feet": "52.02853994685471",
        "status": "1",
        "gpm": "499",
        "street1": "W Rusk St",
        "city": "Marshall",
        "state": "Texas"
      }
    ]
  }
}
```

That is a shortened record. The [API reference](https://developer.firedash.us/docs/)
lists every field and option.

| To search | Send |
| --- | --- |
| Around a point | `latitude`, `longitude` and `distance` in feet, up to 2,640 (half a mile) |
| Inside a rectangle | `bbox` as `minLng,minLat,maxLng,maxLat`, up to 0.5 degrees a side |
| City and utility map data too | Add `include_external=1` to either search |

**Good to know**

- Numbers arrive as strings, and most fields can be `null`.
- `status` is `1` for in service, `0` for out of service and `-1` for unknown.
- With `include_external`, check `is_external` on each record and show its
  `source_label`. Those records come from outside maps, and no fire department has
  verified them through FireDash.
- An empty list means FireDash has no hydrants on record there. It doesn't mean
  there are none.

## Errors

| HTTP status | Meaning | What to do |
| --- | --- | --- |
| 401 | The key is missing, wrong or suspended | Check your key against your [applications](https://developer.firedash.us/hub/?page=apps) |
| 402 | Your evaluation has ended, or a production key has no active subscription | [Subscribe](https://developer.firedash.us/hub/?page=subscribe) |
| 429 | Too many requests | Wait the number of seconds in the `Retry-After` header |

The body says what went wrong: `{"response": {"error": "..."}}`.

## Limits

| | Development key | Production key |
| --- | --- | --- |
| Cost | Free for 1,000 successful requests or 30 days per account, whichever comes first | [Billed by usage](https://developer.firedash.us/#pricing) |
| Records per search | 25 | 500 |
| Requests per minute | 60 | 300 |

There is also a limit of 60 requests a minute from one IP address. The
[pricing page](https://developer.firedash.us/#pricing) has the current terms.

Moving the web map runs a new search, and each one counts toward your allowance.

## Keep your key safe

- **Before you publish an app or website, move the key to your own backend.** Anything
  inside an app or a web page can be extracted, whichever file the key started in. These
  examples are for trying the API on your own devices.
- **Never commit it.** If a key gets out, stop using it and replace it in the
  [Developer Portal](https://developer.firedash.us/hub/?page=apps).

## Help

- [API reference](https://developer.firedash.us/docs/)
- [Developer Portal](https://developer.firedash.us)
- Questions about your account or the API: <developer@firedash.us>
- Something wrong with an example: open an issue here. Don't include your key.

## Terms

The code in this repo is under the [MIT License](LICENSE). That doesn't cover the
FireDash API or its data; the
[API terms](https://firedash.us/legal/?content=developer) do.

Hydrant data can be incomplete or out of date. Don't rely on it alone in an
emergency.
