import re
from mitmproxy import http


def response(flow: http.HTTPFlow) -> None:
    url = flow.request.pretty_url
    if "vehicle/info" in url or "orders/info" in url or "config/v2" in url:
        try:
            body = flow.response.get_text() or ""
        except Exception:
            return
        hits = re.findall(r'"[A-Za-z_]*[Ii]mage[A-Za-z_]*"\s*:\s*"[^"]*"', body)
        hits += re.findall(r'"image"\s*:\s*"[^"]*"', body)
        if hits:
            print("\n==== " + url)
            for h in sorted(set(hits)):
                print("  " + h)
