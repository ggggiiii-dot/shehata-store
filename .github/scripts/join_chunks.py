#!/usr/bin/env python3
"""ينزّل قطع الـAPK من bucket apk-chunks ويجمعها بالترتيب، ويتحقق من sha256 الكلي.

يقرأ بيانات الرفع من متغيّر البيئة PAYLOAD (JSON أرسلته دالة start-apk-publish).
يطبع مسار الملف الناتج في آخر سطر. لو البصمة مختلفة يفشل بلا أي إنشاء release.
"""
import hashlib
import json
import os
import sys
import urllib.request
from pathlib import Path

BUCKET = "apk-chunks"
OUT_DIR = Path("build")


def fetch(url: str, key: str, path: str, destination: Path) -> None:
    request = urllib.request.Request(
        f"{url}/storage/v1/object/{BUCKET}/{path}",
        headers={"apikey": key, "Authorization": f"Bearer {key}"},
    )
    with urllib.request.urlopen(request, timeout=600) as response:
        with destination.open("wb") as handle:
            while True:
                block = response.read(1024 * 1024)
                if not block:
                    break
                handle.write(block)


def main() -> int:
    payload = json.loads(os.environ["PAYLOAD"])
    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]

    upload_id = payload["upload_id"]
    developer_id = payload["developer_id"]
    package_name = payload["package_name"]
    version_code = str(payload["version_code"])
    expected_sha = str(payload["sha256"]).lower()
    chunk_count = int(payload["chunk_count"])
    expected_size = int(payload.get("size_bytes") or 0)

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    target = OUT_DIR / f"{package_name}_{version_code}.apk"
    digest = hashlib.sha256()
    total = 0
    with target.open("wb") as out:
        for index in range(1, chunk_count + 1):
            name = f"part-{index:04d}"
            part = OUT_DIR / name
            fetch(url, key, f"{developer_id}/{upload_id}/{name}", part)
            with part.open("rb") as handle:
                while True:
                    block = handle.read(1024 * 1024)
                    if not block:
                        break
                    digest.update(block)
                    out.write(block)
                    total += len(block)
            part.unlink()
            print(f"joined {name} ({total} bytes so far)")

    actual_sha = digest.hexdigest()
    if actual_sha != expected_sha:
        print(
            "بصمة الملف لا تطابق البصمة المسجلة. لم يُنشأ أي إصدار. "
            f"expected={expected_sha} actual={actual_sha}",
            file=sys.stderr,
        )
        return 1
    if expected_size and total != expected_size:
        print(f"حجم الملف لا يطابق المسجل: expected={expected_size} actual={total}", file=sys.stderr)
        return 1
    print(f"sha256 verified: {actual_sha} size={total}")
    print(target)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
