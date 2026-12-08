#!/usr/bin/env python3
"""Probe the Kong gateway with a token captured from the official Companion app.

Read-only endpoints only. Nothing is written or commanded on the vehicle.

Usage:
    python3 tools/olang_probe.py --token <X-ACCESS-TOKEN> [--uda <X-UDA-UUID>]
                                 [--device-id <ANDROID_ID>]
"""
from __future__ import annotations

import argparse
import json
import sys
import urllib.error
import urllib.request
import uuid

BASE = "https://kong2.olaelectric.com/"

READ_ONLY = [
    ("GET", "thor/v1/vehicle/info"),
    ("GET", "api/config/v2/poll/vehicle/statistics"),
    ("POST", "v1/ride-stats/history/search"),
    ("GET", "thor-stc/v1/users/vehicles/batteryConsumptionStatistics"),
]


def build_headers(token: str, device_id: str, uda: str | None) -> dict[str, str]:
    headers = {
        "X-Device-ID": device_id,
        "X-Request-ID": str(uuid.uuid4()),
        "X-APP-VERSION": "v5.4.1",
        "X-Device-APP": "COMPANION_APP",
        "locale": "en",
        "config_locale": "en",
        "country_code": "IN",
        "User-Agent": "ANDROID",
        "X-ACCESS-TOKEN": token,
        "Content-Type": "application/json",
        "Accept": "application/json",
    }
    if uda:
        headers["X-UDA-UUID"] = uda
    return headers


def call(method: str, path: str, headers: dict[str, str]) -> tuple[int, str]:
    body = None
    if method == "POST":
        body = json.dumps({"pagination": {"limit": 5, "offset": 0}, "searchCriteria": []}).encode()
    request = urllib.request.Request(BASE + path, data=body, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            return response.status, response.read().decode("utf8", "replace")
    except urllib.error.HTTPError as error:
        return error.code, error.read().decode("utf8", "replace")
    except Exception as error:  # noqa: BLE001 - surface any transport failure verbatim
        return 0, f"{type(error).__name__}: {error}"


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--token", required=True, help="X-ACCESS-TOKEN from the official app")
    parser.add_argument("--device-id", default="", help="android_id in use when the token was issued")
    parser.add_argument("--uda", default=None, help="X-UDA-UUID if the app shows one")
    parser.add_argument("--raw", action="store_true", help="print full bodies")
    args = parser.parse_args()

    headers = build_headers(args.token, args.device_id, args.uda)

    failures = 0
    for method, path in READ_ONLY:
        status, body = call(method, path, headers)
        ok = 200 <= status < 300
        failures += 0 if ok else 1
        print(f"{'OK  ' if ok else 'FAIL'} {status:>3}  {method:<4} {path}")
        if args.raw:
            print(body[:2000])
        elif ok:
            try:
                print("        " + json.dumps(json.loads(body))[:300])
            except json.JSONDecodeError:
                print("        <non-JSON response>")

    print()
    if failures == 0:
        print("All read-only calls succeeded — the recovered contract works from your build.")
    elif failures == len(READ_ONLY):
        print("Every call failed. Likely causes: expired token, device-id mismatch, or")
        print("signature gating on the app build. Check the 401/403 bodies above.")
    else:
        print(f"{failures} of {len(READ_ONLY)} failed — partial access, see individual lines.")
    return 0 if failures == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
