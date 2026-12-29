#!/usr/bin/env python3
"""يجعل مجلد الفهرس مطابقًا للتطبيقات المنشورة، ويحذف إصدارات التطبيقات المحذوفة.

الاستخدام: python sync_repo.py fdroid
"""
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.request
from pathlib import Path

MAX_PAGES_BYTES = 95 * 1024 * 1024
DRY_RUN = False

# لا نلمس إلا ملفات حزم تعرفها قاعدة البيانات، ولا نلمس تطبيقي المتجر أبدًا.
PROTECTED_PACKAGES = {"com.mohamedshehata.store", "com.mohamedshehata.storeadmin"}


def api(path, method="GET"):
    if DRY_RUN and method != "GET":
        return []
    url = os.environ["SUPABASE_URL"].rstrip("/")
    key = os.environ["SUPABASE_SERVICE_KEY"]
    request = urllib.request.Request(
        f"{url}/rest/v1/{path}",
        method=method,
        headers={"apikey": key, "Authorization": f"Bearer {key}"},
    )
    with urllib.request.urlopen(request, timeout=60) as response:
        body = response.read()
    return json.loads(body) if body else []


def rows(table, select):
    result = []
    while True:
        page = api(f"{table}?select={select}&order={select}&limit=1000&offset={len(result)}")
        result += page
        if len(page) < 1000:
            return result


def main():
    global DRY_RUN
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    DRY_RUN = "--dry-run" in sys.argv
    root = Path(args[0])
    repo = root / "repo"
    repo.mkdir(parents=True, exist_ok=True)

    apps = rows("public_apps", "id,package_name,version_code,apk_url,apk_size_bytes")
    keep = {f"{a['package_name']}_{a['version_code']}.apk": a for a in apps}

    removed = {r["package_name"] for r in rows("removed_apps", "package_name")}
    existing = {r["package_name"] for r in rows("apps", "package_name")}
    removed -= existing
    removed -= PROTECTED_PACKAGES
    known = (existing | removed) - PROTECTED_PACKAGES

    for apk in sorted(repo.glob("*.apk")):
        if apk.name in keep or apk.name.rsplit("_", 1)[0] not in known:
            continue
        print(f"delete: {apk.name}")
        if not DRY_RUN:
            apk.unlink()

    for meta in (root / "metadata").glob("*.yml"):
        if meta.stem in removed:
            print(f"delete metadata: {meta.name}")
            if not DRY_RUN:
                meta.unlink()

    # 3) تنزيل ما ينقص من الفهرس.
    for name, app in keep.items():
        target = repo / name
        if target.exists() or app["apk_size_bytes"] > MAX_PAGES_BYTES:
            continue
        print(f"download: {name}")
        if DRY_RUN:
            continue
        with urllib.request.urlopen(app["apk_url"], timeout=600) as response, target.open("wb") as out:
            shutil.copyfileobj(response, out)

    if not removed:
        return
    tags = subprocess.run(
        ["gh", "release", "list", "--limit", "1000", "--json", "tagName", "--jq", ".[].tagName"],
        check=True, capture_output=True, text=True,
    ).stdout.split()
    for package in removed:
        if not re.fullmatch(r"[A-Za-z]\w*(\.\w+)+", package, re.ASCII):
            continue
        for tag in tags:
            if re.fullmatch(re.escape(package) + r"-v\d+", tag):
                print(f"delete release: {tag}")
                if not DRY_RUN:
                    subprocess.run(["gh", "release", "delete", tag, "--yes", "--cleanup-tag"], check=True)
        api(f"removed_apps?package_name=eq.{package}", "DELETE")


if __name__ == "__main__":
    main()
