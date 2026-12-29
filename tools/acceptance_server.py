#!/usr/bin/env python3
"""Run read-only acceptance checks against the current public API over SSH."""
import json
import os
import sys
import urllib.error
import urllib.request


BASE = os.environ.get("BASE_URL", "http://127.0.0.1:8081").rstrip("/")
checks = []


def request(method, path, payload=None, token=None, expected=200):
    headers = {"Content-Type": "application/json", "User-Agent": "xiaolai-blog-acceptance/1.0"}
    if token:
        headers["Authorization"] = "Bearer " + token
    body = None if payload is None else json.dumps(payload).encode()
    req = urllib.request.Request(BASE + "/api/v1" + path, method=method, headers=headers, data=body)
    try:
        with urllib.request.urlopen(req, timeout=15) as response:
            status, content = response.status, response.read()
    except urllib.error.HTTPError as error:
        status, content = error.code, error.read()
        error.close()
    if status != expected:
        raise AssertionError(f"{method} {path}: expected HTTP {expected}, got {status}")
    return content


def api(path):
    result = json.loads(request("GET", path))
    if result.get("code") != 200:
        raise AssertionError(f"GET {path}: business code {result.get('code')}")
    return result.get("data")


def rss():
    content = request("GET", "/rss")
    if not content.lstrip().startswith(b"<?xml") or b"<rss" not in content:
        raise AssertionError("RSS response is not an XML feed")


def main():
    public_endpoints = [
        "/articles?page=1&size=1",
        "/music/current",
        "/music/list",
        "/gallery-frames",
        "/gallery/categories",
        "/gallery/images?page=1&size=1",
        "/site/config",
        "/site/about",
    ]
    for endpoint in public_endpoints:
        api(endpoint)
        checks.append(endpoint)

    rss()
    checks.append("/rss")

    # The management API must remain closed to anonymous visitors.
    request("GET", "/admin/articles?page=1&size=1", expected=401)
    checks.append("/admin/articles anonymous 401")

    result = {"ok": True, "base_url": BASE, "checks": checks, "mode": "read-only"}
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    try:
        main()
    except (AssertionError, OSError, ValueError) as error:
        print(json.dumps({"ok": False, "base_url": BASE, "error": str(error)}, ensure_ascii=False, indent=2))
        sys.exit(1)
