#!/usr/bin/env python3
"""Pull the auth chain out of a Proxyman/Chrome HAR export.

Usage:
    python3 tools/har_extract.py capture.har            # summary + token
    python3 tools/har_extract.py capture.har --full     # also bodies and headers

Looks for the endpoints the login flow uses, in order:
    v3/user/call_user -> v4/user/verify_login_signup_otp
    -> v4/user/confirm_login -> thor-stc/v2/consumer/2w/auth
"""
from __future__ import annotations

import argparse
import json
import sys

AUTH_STEPS = [
    ("v1/tokens/initialize", "session bootstrap"),
    ("v3/user/call_user", "OTP request"),
    ("v4/user/initiate_login_signup", "signup start"),
    ("v4/user/verify_login_signup_otp", "OTP verify"),
    ("v4/user/confirm_login", "confirm login"),
    ("v3/user/login", "password login"),
    ("thor-stc/v2/consumer/2w/auth", "token exchange -> X-ACCESS-TOKEN"),
    ("thor-stc/v1/users/onboarding", "onboarding"),
]


def text_of(entry: dict, key: str) -> str:
    value = entry.get(key, {})
    return value.get("text", "") if isinstance(value, dict) else ""


def safe_json(raw: str):
    try:
        return json.loads(raw)
    except Exception:
        return None


def find_token(entries) -> None:
    """X-ACCESS-TOKEN is the OEM token from the exchange call, not the login response."""
    for entry in entries:
        url = entry["request"]["url"]
        if "consumer/2w/auth" not in url:
            continue
        payload = safe_json(text_of(entry["response"], "content"))
        if not payload:
            continue
        body = payload.get("result") or payload.get("data") or payload
        for key in ("oem_auth_token", "access_token"):
            if isinstance(body, dict) and body.get(key):
                print(f"  X-ACCESS-TOKEN ({key}): {body[key]}")
        for key in ("uda_uuid", "uuid"):
            if isinstance(body, dict) and body.get(key):
                print(f"  X-UDA-UUID   ({key}): {body[key]}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("har")
    parser.add_argument("--full", action="store_true", help="print headers and bodies")
    args = parser.parse_args()

    with open(args.har, encoding="utf8") as handle:
        har = json.load(handle)

    entries = har.get("log", {}).get("entries", [])
    print(f"{len(entries)} entries in capture\n")

    seen = 0
    for fragment, label in AUTH_STEPS:
        matches = [e for e in entries if fragment in e["request"]["url"]]
        if not matches:
            continue
        for entry in matches[-2:]:
            seen += 1
            req, res = entry["request"], entry["response"]
            print(f"== {label}: {req['method']} {req['url']}")
            print(f"   status {res.get('status')}  ({entry.get('startedDateTime', '')})")

            ua = next((h["value"] for h in req.get("headers", [])
                       if h["name"].lower() == "user-agent"), None)
            if ua:
                print(f"   User-Agent: {ua}")

            if args.full:
                for header in req.get("headers", []):
                    print(f"   > {header['name']}: {header['value']}")
                if req.get("postData", {}).get("text"):
                    print(f"   body: {req['postData']['text'][:1200]}")
                body = text_of(res, "content")
                if body:
                    print(f"   resp: {body[:1200]}")
            print()

    if not seen:
        print("No auth endpoints found. Check that SSL proxying was enabled for")
        print("apps2.olacabs.com and kong2.olaelectric.com, then log out and back in.")
        return 1

    print("== tokens")
    find_token(entries)
    print("\nIf nothing printed above, the exchange call is missing from the capture.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
