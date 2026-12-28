#!/usr/bin/env python3
"""يحدّث صف التطبيق بعد النشر: رابط الـAPK على GitHub، الحجم، البصمة، وقت النشر.

الاستخدام: python update_app_row.py app.json <apk_url> <sha256> <size_bytes>
"""
import datetime
import json
import os
import sys
import urllib.request
from pathlib import Path

def main() -> int:
    app = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    apk_url, sha256, size_bytes = sys.argv[2], sys.argv[3], int(sys.argv[4])

    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]
    published_at = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    payload = json.dumps({
        "apk_url": apk_url,
        "apk_sha256": sha256,
        "apk_size_bytes": size_bytes,
        "apk_path": "",
        "published_at": published_at,
    })

    request = urllib.request.Request(
        f"{url}/rest/v1/apps?id=eq.{app['id']}",
        data=payload.encode("utf-8"),
        method="PATCH",
        headers={
            "apikey": key,
            "Authorization": f"Bearer {key}",
            "Content-Type": "application/json",
            "Prefer": "return=minimal",
        },
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        print(response.status)
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
