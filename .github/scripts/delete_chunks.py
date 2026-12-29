#!/usr/bin/env python3
"""يحذف قطع الرفع بعد نجاح النشر."""
import json
import os
import urllib.request

BUCKET = "apk-chunks"


def main() -> int:
    payload = json.loads(os.environ["PAYLOAD"])
    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]
    prefix = f"{payload['developer_id']}/{payload['upload_id']}"
    prefixes = [f"{prefix}/part-{i:04d}" for i in range(1, int(payload["chunk_count"]) + 1)]
    request = urllib.request.Request(
        f"{url}/storage/v1/object/{BUCKET}",
        data=json.dumps({"prefixes": prefixes}).encode(),
        method="DELETE",
        headers={
            "apikey": key,
            "Authorization": f"Bearer {key}",
            "Content-Type": "application/json",
        },
    )
    with urllib.request.urlopen(request, timeout=120) as response:
        print(f"deleted {len(prefixes)} chunks: {response.status}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
