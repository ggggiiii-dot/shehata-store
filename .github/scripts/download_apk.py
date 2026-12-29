#!/usr/bin/env python3
"""ينزّل ملف الـAPK المؤقت من مخزن apk-staging إلى مجلد الفهرس.

الاستخدام: python download_apk.py app.json fdroid/repo
يطبع مسار الملف الناتج في آخر سطر.
"""
import json
import os
import shutil
import sys
import urllib.request
from pathlib import Path

def main() -> int:
    app = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    target_dir = Path(sys.argv[2])
    target_dir.mkdir(parents=True, exist_ok=True)

    apk_path = app.get("apk_path") or ""
    if not apk_path:
        print("app has no apk_path", file=sys.stderr)
        return 1

    if apk_path.startswith("http"):
        # المسار الأساسي: الملف مرفوع كـasset على GitHub Releases من دالة upload-apk.
        token = os.environ.get("GH_TOKEN") or os.environ.get("GITHUB_TOKEN") or ""
        headers = {"Accept": "application/octet-stream"}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        request = urllib.request.Request(apk_path, headers=headers)
    else:
        # مسار قديم (مخزن apk-staging) — يبقى للتوافق فقط.
        url = os.environ["SUPABASE_URL"].rstrip("/")
        key = os.environ["SUPABASE_SERVICE_KEY"]
        request = urllib.request.Request(
            f"{url}/storage/v1/object/apk-staging/{apk_path}",
            headers={"apikey": key, "Authorization": f"Bearer {key}"},
        )
    file_name = f"{app['package_name']}_{app['version_code']}.apk"
    destination = target_dir / file_name
    with urllib.request.urlopen(request, timeout=600) as response:
        with destination.open("wb") as handle:
            shutil.copyfileobj(response, handle, 1024 * 1024)
    print(destination)
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
