from mitmproxy import http


def response(flow: http.HTTPFlow) -> None:
    url = flow.request.pretty_url
    if "ride-stats/history/search" in url or "ride-stats/search" in url:
        print("\n==== " + flow.request.method + " " + url)
        try:
            print("REQ: " + (flow.request.get_text() or ""))
        except Exception as e:
            print("REQ err " + str(e))
        try:
            body = flow.response.get_text() or ""
            print("RESP(" + str(flow.response.status_code) + ", " + str(len(body)) + "B): " + body[:2500])
        except Exception as e:
            print("RESP err " + str(e))
