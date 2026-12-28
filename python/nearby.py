"""Fire hydrants near a point, nearest first.

    python3 nearby.py [latitude] [longitude] [distance in feet, up to 2640]
"""
import sys

from firedash import FireDashError, search_hydrants

defaults = ["32.546471", "-94.371426", "1000"]
given = sys.argv[1:4]
latitude, longitude, distance = given + defaults[len(given):]

try:
    hydrants = search_hydrants(latitude=latitude, longitude=longitude, distance=distance)
except FireDashError as error:
    print(error, file=sys.stderr)
    if error.retry_after:
        print(f"Try again in {error.retry_after} seconds.", file=sys.stderr)
    sys.exit(1)

STATUS = {"1": "In service", "0": "OUT OF SERVICE"}

print(f"{len(hydrants)} hydrant(s) within {distance} ft of {latitude}, {longitude}\n")
for h in hydrants:
    # Numbers arrive as strings, and any field can be null.
    feet = round(float(h.get("distance_in_feet") or 0))
    status = STATUS.get(str(h.get("status")), "Status unknown")
    gpm = float(h.get("gpm") or 0)
    flow = f"{gpm:g} GPM" if gpm > 0 else "flow not listed"
    address = ", ".join(filter(None, [h.get("street1"), h.get("city"), h.get("state")]))
    print(f"{feet:>5} ft  {status}, {flow}  {address}")
