"""Conservative CI scope detection and lightweight documentation checks."""
import os
from pathlib import Path
import re
import subprocess
import sys
from urllib.parse import unquote

ROOT = Path(__file__).resolve().parents[1]
DOCS = {"README.md", "CHANGELOG.md", "Roadmap.md", "llms.txt", "llms-full.txt"}


def is_doc(path):
    return path in DOCS or (path.startswith("docs/") and path.endswith(".md"))


def docs_only():
    if os.environ.get("EVENT_NAME") != "pull_request":
        return False  # Main pushes and manual runs always validate the build.
    base, head = (os.environ.get(k, "") for k in ("BASE_SHA", "HEAD_SHA"))
    if not all(re.fullmatch(r"[0-9a-f]{40}", x) for x in (base, head)):
        return False
    try:
        raw = subprocess.check_output(["git", "diff", "--no-renames", "--name-only", "-z", base + "..." + head], cwd=ROOT)
        paths = [os.fsdecode(p) for p in raw.split(b"\0") if p]
        return bool(paths) and all(is_doc(p) for p in paths)
    except (OSError, subprocess.CalledProcessError):
        return False


def validate():
    files = [ROOT / p for p in sorted(DOCS)] + sorted((ROOT / "docs").rglob("*.md"))
    errors = []
    for file in files:
        try:
            content = file.read_text(encoding="utf-8")
            if not content.strip():
                errors.append(f"{file}: empty document")
            # Check ordinary inline relative Markdown links outside fenced code.
            prose = re.sub(r"(?ms)^```.*?^```[^\n]*", "", content)
            for target in re.findall(r"\]\(([^\s)]+)\)", prose):
                if target.startswith(("#", "/")) or re.match(r"^[a-zA-Z][a-zA-Z0-9+.-]*:", target):
                    continue
                path = unquote(target.split("#", 1)[0])
                if path and not (file.parent / path).exists():
                    errors.append(f"{file.relative_to(ROOT)}: missing link {target}")
        except (OSError, UnicodeError) as exc:
            errors.append(str(exc))
    if errors:
        raise SystemExit("\n".join(errors))
    print(f"Validated {len(files)} documentation files (UTF-8, nonempty, relative link targets).")


if __name__ == "__main__":
    if sys.argv[1:] == ["scope"]:
        result = str(docs_only()).lower()
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
            output.write(f"docs_only={result}\n")
        print(f"Documentation-only PR: {result}")
    elif sys.argv[1:] == ["validate"]:
        validate()
    else:
        raise SystemExit("Usage: ci-docs.py scope|validate")
