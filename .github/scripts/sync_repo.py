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

# ملفات نُديرها نحن فقط. أي ملف مش مسجّل هنا لا يُلمس أبدًا.
MANIFEST = ".managed-apks.json"
# تطبيقات المتجر نفسه لا تُحذف من الفهرس مهما كان حال الجداول.
PROTECTED_PREFIXES = ("com.mohamedshehata.",)


def load_manifest(root: Path) -> set:
    path = root / MANIFEST
    if not path.exists():
        return set()
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
        return set(data) if isinstance(data, list) else set()
    except Exception:
        return set()


def save_manifest(root: Path, names: set) -> None:
    (root / MANIFEST).write_text(
        json.dumps(sorted(names), ensure_ascii=False, indent=2), encoding="utf-8"
    )


def is_protected(name: str) -> bool:
    return any(name.startswith(prefix) for prefix in PROTECTED_PREFIXES)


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
    global DRY_RUN
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    DRY_RUN = "--dry-run" in sys.argv
    root = Path(args[0])
    repo = root / "repo"
    repo.mkdir(parents=True, exist_ok=True)

    apps = rows("public_apps", "id,package_name,version_code,apk_url,apk_size_bytes")
    keep = {f"{a['package_name']}_{a['version_code']}.apk": a for a in apps}
    packages = {a["package_name"] for a in apps}

    managed = load_manifest(root)

    # 1) حذف محدود: ملفات سجّلناها بأنفسنا فقط، وليست ضمن المنشور، وغير محمية.
    for apk in sorted(repo.glob("*.apk")):
        if apk.name in keep:
            continue
        if is_protected(apk.name):
            print(f"skip protected: {apk.name}")
            continue
        if apk.name not in managed:
            print(f"skip unmanaged: {apk.name}")
            continue
        print(f"delete managed: {apk.name}")
        if not DRY_RUN:
            apk.unlink()
        managed.discard(apk.name)

    # 2) بيانات وصفية: تُحذف فقط لحزمة أُزيلت فعليًا من قاعدة البيانات.
    removed = {r["package_name"] for r in rows("removed_apps", "package_name")}
    removed -= {r["package_name"] for r in rows("apps", "package_name")}
    removed = {p for p in removed if not is_protected(p)}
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
        managed.add(name)

    if not DRY_RUN:
        save_manifest(root, managed)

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
