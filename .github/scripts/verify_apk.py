#!/usr/bin/env python3
"""يتحقق أن ملف APK يطابق ما في قاعدة البيانات: اسم الحزمة، رقم الإصدار، البصمة.

الاستخدام: python verify_apk.py app.json fdroid/repo
يفشل (exit 1) عند أي اختلاف، فتبقى حالة النشر في GitHub Actions حمراء ولا يُنشر شيء.
"""
import hashlib
import json
import sys
from pathlib import Path

from androguard.core.apk import APK  # androguard >= 4

def sha256_of(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()

def main() -> int:
    app = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    repo_dir = Path(sys.argv[2])
    apk_file = repo_dir / f"{app['package_name']}_{app['version_code']}.apk"
    if not apk_file.exists():
        print(f"missing apk: {apk_file}", file=sys.stderr)
        return 1

    parsed = APK(str(apk_file))
    package_name = parsed.get_package()
    version_code = parsed.get_androidversion_code()

    if package_name != app["package_name"]:
        print(f"package mismatch: file={package_name} db={app['package_name']}", file=sys.stderr)
        return 1
    if str(version_code) != str(app["version_code"]):
        print(f"version mismatch: file={version_code} db={app['version_code']}", file=sys.stderr)
        return 1

    digest = sha256_of(apk_file)
    if app.get("apk_sha256") and app["apk_sha256"] != digest:
        print(f"sha256 mismatch: file={digest} db={app['apk_sha256']}", file=sys.stderr)
        return 1

    print(f"verified {package_name} versionCode={version_code} sha256={digest}")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
