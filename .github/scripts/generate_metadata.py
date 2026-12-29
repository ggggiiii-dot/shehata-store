#!/usr/bin/env python3
"""يكتب ملف بيانات F-Droid لكل تطبيق: fdroid/metadata/<package>.yml

الاستخدام: python generate_metadata.py app.json fdroid/metadata
الحقول هنا هي التي يقرأها fdroid update لبناء الفهرس.
"""
import json
import sys
from pathlib import Path

TEMPLATE = """\
Categories:
  - {category}
License: Unknown
AuthorName: {author}
WebSite: {website}
SourceCode: {source}
IssueTracker: {issues}
Name: {name}
Summary: {summary}
Description: |
{description}
"""

def indent(text: str, spaces: int = 2) -> str:
    pad = " " * spaces
    # رموز التحكم تُفسد ملف YAML فيتوقف النشر كله
    text = "".join(c for c in text if c.isprintable() or c in "\n\r")
    return "\n".join(pad + line for line in text.strip().splitlines())

def main() -> int:
    app = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
    metadata_dir = Path(sys.argv[2])
    metadata_dir.mkdir(parents=True, exist_ok=True)

    owner = app.get("github_owner") or ""
    repo = app.get("github_repo") or ""
    binary_url = app.get("apk_url") or ""

    def q(value: str) -> str:
        return json.dumps(value, ensure_ascii=False)

    content = TEMPLATE.format(
        category=q(app.get("category") or "Other"),
        author=q(app.get("developer_name") or "Unknown"),
        website=q(app.get("website_url") or binary_url),
        source=q(app.get("source_code_url") or f"https://github.com/{owner}/{repo}"),
        issues=q(app.get("issue_tracker_url") or f"https://github.com/{owner}/{repo}/issues"),
        name=q(app.get("store_name_en") or app.get("store_name_ar") or app["package_name"]),
        summary=q((app.get("short_description") or "").replace("\n", " ")),
        description=indent(app.get("long_description") or ""),
    )

    target = metadata_dir / f"{app['package_name']}.yml"
    target.write_text(content, encoding="utf-8")
    print(target)
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
