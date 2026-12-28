#!/usr/bin/env python3
"""يحذف ملف الـAPK من مخزن apk-staging بعد نقله إلى GitHub Release.

الاستخدام: python delete_staged_apk.py app.json
"""
import json
import os
import sys
import urllib.request
from pathlib import Path

def main() -> int:
    app = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    apk_path = app.get("apk_path") or ""
    if not apk_path:
        print("nothing to delete")
        return 0

    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]
    request = urllib.request.Request(
        f"{url}/storage/v1/object/apk-staging/{apk_path}",
        method="DELETE",
        headers={"apikey": key, "Authorization": f"Bearer {key}"},
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        print(response.status)
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
