#!/usr/bin/env python3
"""يجلب صف التطبيق من Supabase بمفتاح الخدمة ويطبعه JSON.

الاستخدام: python fetch_app.py <app_id> > app.json
يقرأ SUPABASE_URL و SUPABASE_SERVICE_KEY من متغيرات البيئة.
"""
import json
import os
import re
import uuid
import sys
import urllib.request

def main() -> int:
    if len(sys.argv) < 2:
        print("usage: fetch_app.py <app_id>", file=sys.stderr)
        return 2
    app_id = str(uuid.UUID(sys.argv[1]))
    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]

    request = urllib.request.Request(
        f"{url}/rest/v1/apps?id=eq.{app_id}&select=*",
        headers={"apikey": key, "Authorization": f"Bearer {key}"},
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        rows = json.load(response)
    if not rows:
        print(f"app {app_id} not found", file=sys.stderr)
        return 1
    app = rows[0]
    path = app.get("apk_path") or ""
    if (app.get("status") != "approved"
            or not re.fullmatch(r"[A-Za-z]\w*(\.\w+)+", app["package_name"], re.ASCII)
            or not path.startswith(app["developer_id"] + "/") or ".." in path):
        print("app not approved or has unsafe data", file=sys.stderr)
        return 1
    print(json.dumps(rows[0], ensure_ascii=False, indent=2))
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
