#!/usr/bin/env python3
"""يحذف أي قطع رفع أقدم من 24 ساعة (رفع فشل أو لم يُستكمل)."""
import json
import os
import urllib.request
from datetime import datetime, timedelta, timezone

BUCKET = "apk-chunks"
MAX_AGE = timedelta(hours=24)


def call(url: str, key: str, path: str, body: dict, method: str = "POST"):
    request = urllib.request.Request(
        f"{url}{path}",
        data=json.dumps(body).encode(),
        method=method,
        headers={
            "apikey": key,
            "Authorization": f"Bearer {key}",
            "Content-Type": "application/json",
        },
    )
    with urllib.request.urlopen(request, timeout=120) as response:
        return json.loads(response.read() or b"[]")


def main() -> int:
    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]
    cutoff = datetime.now(timezone.utc) - MAX_AGE
    stale = []

    for developer in call(url, key, f"/storage/v1/object/list/{BUCKET}", {"prefix": "", "limit": 200}):
        dev_prefix = developer["name"]
        for upload in call(url, key, f"/storage/v1/object/list/{BUCKET}", {"prefix": f"{dev_prefix}/", "limit": 200}):
            upload_prefix = f"{dev_prefix}/{upload['name']}"
            files = call(url, key, f"/storage/v1/object/list/{BUCKET}", {"prefix": f"{upload_prefix}/", "limit": 200})
            if not files:
                continue
            newest = max(
                datetime.fromisoformat(str(f.get("updated_at") or f.get("created_at")).replace("Z", "+00:00"))
                for f in files
            )
            if newest < cutoff:
                stale.extend(f"{upload_prefix}/{f['name']}" for f in files)

    if not stale:
        print("no stale chunks")
        return 0
    call(url, key, f"/storage/v1/object/{BUCKET}", {"prefixes": stale}, method="DELETE")
    print(f"deleted {len(stale)} stale chunk files")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
