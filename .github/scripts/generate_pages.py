#!/usr/bin/env python3
"""ينشئ صفحات HTML بسيطة على GitHub Pages لكل صفحة مطوّر ولكل تطبيق منشور.

الغرض: أن يعمل الرابط العادي (https://.../p/username) داخل المتجر عبر المخطط الخاص
shehata-store:// حتى لو لم يُفعّل التحقق من النطاق (App Links).

الاستخدام: python generate_pages.py site_dir
"""
import html
import json
import os
import sys
import urllib.request
from pathlib import Path

def fetch_rows(table: str, select: str) -> list:
    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]
    request = urllib.request.Request(
        f"{url}/rest/v1/{table}?select={select}&limit=1000",
        headers={"apikey": key, "Authorization": f"Bearer {key}"},
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)

def page_html(title: str, deep_link: str, store_link: str) -> str:
    safe_title = html.escape(title)
    return f"""<!doctype html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>{safe_title}</title>
  <meta http-equiv="refresh" content="0; url={html.escape(deep_link)}">
</head>
<body style="font-family: sans-serif; background:#0B1220; color:#fff; padding:24px">
  <h1>{safe_title}</h1>
  <p>جارٍ فتح الصفحة داخل التطبيق…</p>
  <p><a style="color:#6FA8FF" href="{html.escape(deep_link)}">افتح في التطبيق</a></p>
  <p><a style="color:#9CC4FF" href="{html.escape(store_link)}">تثبيت المتجر</a></p>
</body>
</html>
"""

def main() -> int:
    site = Path(sys.argv[1])
    developers = fetch_rows("public_developers", "username,page_name,full_name_ar")
    apps = fetch_rows("public_apps", "id,store_name_ar,store_name_en")

    for developer in developers:
        name = developer.get("page_name") or developer.get("full_name_ar") or developer["username"]
        target = site / "p" / developer["username"]
        target.mkdir(parents=True, exist_ok=True)
        (target / "index.html").write_text(
            page_html(
                name,
                f"shehata-store://page/{developer['username']}",
                os.environ.get("STORE_APK_URL", "#"),
            ),
            encoding="utf-8",
        )

    for app in apps:
        name = app.get("store_name_ar") or app.get("store_name_en") or app["id"]
        target = site / "a" / app["id"]
        target.mkdir(parents=True, exist_ok=True)
        (target / "index.html").write_text(
            page_html(
                name,
                f"shehata-store://app/{app['id']}",
                os.environ.get("STORE_APK_URL", "#"),
            ),
            encoding="utf-8",
        )

    print(f"pages generated: {len(developers)} developers, {len(apps)} apps")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
