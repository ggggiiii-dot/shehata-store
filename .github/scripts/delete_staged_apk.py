#!/usr/bin/env python3
"""يحذف الملف المؤقت بعد نقله إلى GitHub Release.

الاستخدام: python delete_staged_apk.py app.json
"""
import json
import sys
from pathlib import Path

import staging


def main() -> int:
    app = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    apk_path = app.get("apk_path") or ""
    if apk_path:
        staging.delete(*staging.locate(apk_path))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
