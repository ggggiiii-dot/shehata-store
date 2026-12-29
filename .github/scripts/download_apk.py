#!/usr/bin/env python3
"""ينزّل ملف APK المؤقت (ويجمع قطعه) إلى مجلد الفهرس.

الاستخدام: python download_apk.py app.json fdroid/repo
"""
import json
import sys
from pathlib import Path

import staging


def main() -> int:
    app = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    target_dir = Path(sys.argv[2])
    target_dir.mkdir(parents=True, exist_ok=True)
    apk_path = app.get("apk_path") or ""
    if not apk_path:
        print("app has no apk_path", file=sys.stderr)
        return 1

    destination = target_dir / f"{app['package_name']}_{app['version_code']}.apk"
    staging.download(apk_path, destination)
    print(destination)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
