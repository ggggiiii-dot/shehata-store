#!/usr/bin/env python3
"""يحذف قطعًا عمرها أكثر من 24 ساعة ولا ينتظرها أي طلب مراجعة."""
import json
import urllib.request
from datetime import datetime, timedelta, timezone

import staging

BUCKET = "apk-chunks"
MAX_AGE = timedelta(hours=24)


def load(req):
    with urllib.request.urlopen(req, timeout=120) as response:
        return json.load(response)


def list_all(prefix):
    result = []
    while True:
        body = {"prefix": prefix, "limit": 100, "offset": len(result)}
        page = load(staging.request(f"/storage/v1/object/list/{BUCKET}", "POST", body))
        result += page
        if len(page) < 100:
            return result


def waiting():
    """مجلدات الرفع التي لم تُرفض ولم تُنشر بعد."""
    used = set()
    for table in ("apps", "app_versions"):
        offset = 0
        while True:
            rows = load(staging.request(
                f"/rest/v1/{table}?select=apk_path&apk_path=neq.&status=neq.rejected"
                f"&order=id&limit=1000&offset={offset}"
            ))
            used.update(row["apk_path"].rsplit("/", 1)[0] for row in rows)
            if len(rows) < 1000:
                break
            offset += 1000
    return used


def main() -> int:
    keep = waiting()
    cutoff = datetime.now(timezone.utc) - MAX_AGE
    stale = []
    for developer in list_all(""):
        for upload in list_all(f"{developer['name']}/"):
            folder = f"{developer['name']}/{upload['name']}"
            if folder in keep:
                continue
            files = list_all(f"{folder}/")
            times = [
                datetime.fromisoformat((f.get("updated_at") or f["created_at"]).replace("Z", "+00:00"))
                for f in files
            ]
            if times and max(times) < cutoff:
                stale += [f"{folder}/{f['name']}" for f in files]

    for start in range(0, len(stale), 500):
        staging.delete(BUCKET, stale[start:start + 500])
    print(f"stale chunk files: {len(stale)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
