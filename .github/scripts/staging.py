"""ملف APK المؤقت في Supabase: إما قطع في apk-chunks أو ملف قديم في apk-staging."""
import json
import os
import re
import shutil
import urllib.request


def locate(apk_path):
    """يرجّع (المخزن، قائمة المسارات)."""
    match = re.fullmatch(r"([0-9a-f-]+/[0-9a-f-]+)/chunks-(\d+)", apk_path)
    if match:
        prefix, count = match.group(1), int(match.group(2))
        return "apk-chunks", [f"{prefix}/part-{i:04d}" for i in range(1, count + 1)]
    if "://" in apk_path or ".." in apk_path:
        raise SystemExit(f"unsafe apk_path: {apk_path}")
    return "apk-staging", [apk_path]


def request(path, method="GET", body=None):
    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]
    headers = {"apikey": key, "Authorization": f"Bearer {key}"}
    data = None
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    return urllib.request.Request(f"{url}{path}", data=data, method=method, headers=headers)


def download(apk_path, destination):
    bucket, parts = locate(apk_path)
    with open(destination, "wb") as out:
        for part in parts:
            with urllib.request.urlopen(request(f"/storage/v1/object/{bucket}/{part}"), timeout=600) as response:
                shutil.copyfileobj(response, out, 1024 * 1024)


def delete(bucket, paths):
    body = {"prefixes": paths}
    with urllib.request.urlopen(request(f"/storage/v1/object/{bucket}", "DELETE", body), timeout=120) as response:
        print(f"deleted {len(paths)} files: {response.status}")
