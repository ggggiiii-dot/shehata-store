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


def api(path, method="GET"):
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
    root = Path(sys.argv[1])
    repo = root / "repo"
    repo.mkdir(parents=True, exist_ok=True)

    apps = rows("public_apps", "id,package_name,version_code,apk_url,apk_size_bytes")
    keep = {f"{a['package_name']}_{a['version_code']}.apk": a for a in apps}
    packages = {a["package_name"] for a in apps}

    for apk in repo.glob("*.apk"):
        if apk.name not in keep:
            apk.unlink()
    for meta in (root / "metadata").glob("*.yml"):
        if meta.stem not in packages:
            meta.unlink()

    for name, app in keep.items():
        target = repo / name
        if target.exists() or app["apk_size_bytes"] > MAX_PAGES_BYTES:
            continue
        with urllib.request.urlopen(app["apk_url"], timeout=600) as response, target.open("wb") as out:
            shutil.copyfileobj(response, out)

    removed = {r["package_name"] for r in rows("removed_apps", "package_name")}
    removed -= {r["package_name"] for r in rows("apps", "package_name")}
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
                subprocess.run(["gh", "release", "delete", tag, "--yes", "--cleanup-tag"], check=True)
        api(f"removed_apps?package_name=eq.{package}", "DELETE")


if __name__ == "__main__":
    main()
