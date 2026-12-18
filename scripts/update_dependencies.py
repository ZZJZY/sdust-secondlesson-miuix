#!/usr/bin/env python3
"""Resolve the latest dependency versions from Maven metadata and update Gradle build files.

Only the Python standard library is required, so it can run on a bare GitHub Actions runner.

Policy:
  * AGP / Kotlin / AndroidX / COUI / ZXing / Rhino: latest stable release only
    (alpha / beta / rc / snapshot are ignored).
  * Miuix: latest stable or ``-rcNN`` release, because Miuix publishes rc builds as its
    newest artifacts and the project intentionally tracks them.
"""

from __future__ import annotations

import argparse
import re
import sys
import time
import urllib.request
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from pathlib import Path

ROOT_DEFAULT = Path(__file__).resolve().parent.parent

GOOGLE_REPOS = [
    "https://dl.google.com/dl/android/maven2",
    "https://maven.aliyun.com/repository/google",
]
CENTRAL_REPOS = [
    "https://repo1.maven.org/maven2",
    "https://maven.aliyun.com/repository/public",
]


@dataclass
class Result:
    name: str
    old: str
    new: str
    present: bool = True

    @property
    def changed(self) -> bool:
        return self.present and self.old != self.new

    @property
    def status(self) -> str:
        if not self.present:
            return "当前分支未使用"
        return "已更新" if self.changed else "已是最新"


# ---------------------------------------------------------------------------
# Version parsing / comparison
# ---------------------------------------------------------------------------

_PRERELEASE_RANKS = {
    "snapshot": 0,
    "dev": 1,
    "alpha": 2,
    "a": 2,
    "beta": 3,
    "b": 3,
    "milestone": 4,
    "m": 4,
    "rc": 5,
    "cr": 5,
}


def version_key(version: str) -> tuple:
    """Return a sortable key for a Maven version string (best effort, no external deps)."""
    core = version.split("+", 1)[0]
    if "-" in core:
        base, pre = core.split("-", 1)
    else:
        base, pre = core, None

    numbers = [int(n) for n in re.findall(r"\d+", base)]
    while len(numbers) < 4:
        numbers.append(0)

    if pre is None:
        # Stable release sorts above any pre-release of the same base version.
        return (tuple(numbers), 1, 0, 0, version)

    match = re.match(r"([A-Za-z]+)[.-]?(\d*)", pre)
    if match:
        tag = match.group(1).lower()
        number = int(match.group(2)) if match.group(2) else 0
    else:
        tag, number = pre.lower(), 0
    rank = _PRERELEASE_RANKS.get(tag, -1)
    return (tuple(numbers), 0, rank, number, pre)


def is_stable(version: str) -> bool:
    return re.fullmatch(r"\d+(?:\.\d+)*", version) is not None


def is_stable_or_rc(version: str) -> bool:
    return is_stable(version) or re.fullmatch(r"\d+(?:\.\d+)*-rc\d*", version, re.IGNORECASE) is not None


# ---------------------------------------------------------------------------
# Maven metadata
# ---------------------------------------------------------------------------


def fetch_versions(path: str, repos: list[str]) -> list[str]:
    """Fetch ``path/maven-metadata.xml`` from the first reachable repository."""
    errors: list[str] = []
    for repo in repos:
        url = f"{repo.rstrip('/')}/{path.lstrip('/')}/maven-metadata.xml"
        for attempt in range(1, 3):
            try:
                req = urllib.request.Request(url, headers={"User-Agent": "erke-update-dependencies"})
                with urllib.request.urlopen(req, timeout=25) as resp:
                    data = resp.read()
                root = ET.fromstring(data)
                versions = [el.text.strip() for el in root.iter("version") if el.text and el.text.strip()]
                if versions:
                    return versions
                errors.append(f"{url}: no <version> entries")
                break
            except Exception as exc:  # noqa: BLE001 - report every mirror failure at the end
                errors.append(f"{url} (attempt {attempt}): {exc}")
                time.sleep(1)
    raise RuntimeError("; ".join(errors))


def latest_version(versions: list[str], allow_rc: bool) -> str:
    candidates = [v for v in versions if (is_stable_or_rc(v) if allow_rc else is_stable(v))]
    if not candidates:
        raise RuntimeError("no matching versions in Maven metadata")
    return max(candidates, key=version_key)


# ---------------------------------------------------------------------------
# Gradle file patching
# ---------------------------------------------------------------------------


def patch_plugin(text: str, plugin_id: str, version: str) -> tuple[str, bool]:
    pattern = re.compile(
        r"(id\s+['\"]" + re.escape(plugin_id) + r"['\"]\s+version\s+['\"])([^'\"]+)(['\"])"
    )
    new_text, count = pattern.subn(lambda m: f"{m.group(1)}{version}{m.group(3)}", text)
    return new_text, count > 0


def patch_dependency(text: str, group: str, artifact: str, version: str) -> tuple[str, bool]:
    pattern = re.compile(
        r"(implementation\s+['\"])" + re.escape(f"{group}:{artifact}:") + r"([^'\"]+)(['\"])"
    )
    new_text, count = pattern.subn(
        lambda m: f"{m.group(1)}{group}:{artifact}:{version}{m.group(3)}", text
    )
    return new_text, count > 0


def read_text(path: Path) -> str:
    with open(path, "r", encoding="utf-8", newline="") as f:
        return f.read()


def write_text(path: Path, text: str) -> None:
    with open(path, "w", encoding="utf-8", newline="") as f:
        f.write(text)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT_DEFAULT, help="repository root")
    parser.add_argument("--report", type=Path, help="write a Markdown report to this path")
    args = parser.parse_args()

    root: Path = args.root.resolve()
    root_build = root / "build.gradle"
    app_build = root / "app" / "build.gradle"
    if not root_build.exists() or not app_build.exists():
        print(f"error: {root} does not look like the project root", file=sys.stderr)
        return 2

    results: list[Result] = []
    root_text = read_text(root_build)
    app_text = read_text(app_build)

    # --- Gradle plugin versions (root build.gradle) ---
    agp_versions = fetch_versions("com/android/tools/build/gradle", GOOGLE_REPOS)
    agp_stable = latest_version(agp_versions, allow_rc=False)
    root_text, found = patch_plugin(root_text, "com.android.application", agp_stable)
    results.append(Result("AGP (com.android.application)", "", agp_stable, present=found))

    kotlin_versions = fetch_versions("org/jetbrains/kotlin/kotlin-gradle-plugin", CENTRAL_REPOS)
    kotlin_stable = latest_version(kotlin_versions, allow_rc=False)
    # Both Kotlin plugins must stay on the same version.
    kotlin_present = False
    for plugin_id in ("org.jetbrains.kotlin.android", "org.jetbrains.kotlin.plugin.compose"):
        root_text, ok = patch_plugin(root_text, plugin_id, kotlin_stable)
        kotlin_present = kotlin_present or ok
    results.append(Result("Kotlin (android + compose 插件)", "", kotlin_stable, present=kotlin_present))

    # Record the previous plugin versions so the report can show old -> new.
    old_agp = re.search(r"id\s+'com\.android\.application'\s+version\s+'([^']+)'", read_text(root_build))
    old_kotlin = re.search(r"id\s+'org\.jetbrains\.kotlin\.android'\s+version\s+'([^']+)'", read_text(root_build))
    results[0].old = old_agp.group(1) if old_agp else ""
    results[1].old = old_kotlin.group(1) if old_kotlin else ""

    # --- Library dependencies (app/build.gradle) ---
    # (display name, group, artifact, metadata path, repos, allow_rc)
    deps = [
        ("androidx.core:core-ktx", "androidx.core", "core-ktx",
         "androidx/core/core-ktx", GOOGLE_REPOS, False),
        ("androidx.activity:activity-compose", "androidx.activity", "activity-compose",
         "androidx/activity/activity-compose", GOOGLE_REPOS, False),
        ("Miuix ui", "top.yukonga.miuix.kmp", "miuix-ui-android",
         "top/yukonga/miuix/kmp/miuix-ui-android", CENTRAL_REPOS, True),
        ("Miuix icons-symbol", "top.yukonga.miuix.kmp", "miuix-icons-symbol-android",
         "top/yukonga/miuix/kmp/miuix-icons-symbol-android", CENTRAL_REPOS, True),
        ("Miuix blur", "top.yukonga.miuix.kmp", "miuix-blur-android",
         "top/yukonga/miuix/kmp/miuix-blur-android", CENTRAL_REPOS, True),
        ("Miuix glass", "top.yukonga.miuix.kmp", "miuix-glass-android",
         "top/yukonga/miuix/kmp/miuix-glass-android", CENTRAL_REPOS, True),
        ("COUI ui", "io.github.suqi8.coui.kmp", "coui-ui-android",
         "io/github/suqi8/coui/kmp/coui-ui-android", CENTRAL_REPOS, False),
        ("COUI icons", "io.github.suqi8.coui.kmp", "coui-icons-android",
         "io/github/suqi8/coui/kmp/coui-icons-android", CENTRAL_REPOS, False),
        ("COUI blur", "io.github.suqi8.coui.kmp", "coui-blur-android",
         "io/github/suqi8/coui/kmp/coui-blur-android", CENTRAL_REPOS, False),
        ("ZXing core", "com.google.zxing", "core",
         "com/google/zxing/core", CENTRAL_REPOS, False),
        ("Rhino", "org.mozilla", "rhino",
         "org/mozilla/rhino", CENTRAL_REPOS, False),
    ]

    # Deduplicate metadata requests by path.
    metadata_cache: dict[str, list[str]] = {}
    for display, group, artifact, meta_path, repos, allow_rc in deps:
        coord = f"{group}:{artifact}"
        match = re.search(
            r"implementation\s+['\"]" + re.escape(coord) + r":([^'\"]+)['\"]", app_text
        )
        if not match:
            results.append(Result(display, "", "", present=False))
            continue
        old_version = match.group(1)
        if meta_path not in metadata_cache:
            metadata_cache[meta_path] = fetch_versions(meta_path, repos)
        new_version = latest_version(metadata_cache[meta_path], allow_rc)
        app_text, _ = patch_dependency(app_text, group, artifact, new_version)
        results.append(Result(display, old_version, new_version))

    # --- Write back changed files ---
    changed_files: list[str] = []
    if root_text != read_text(root_build):
        write_text(root_build, root_text)
        changed_files.append(root_build.relative_to(root).as_posix())
    if app_text != read_text(app_build):
        write_text(app_build, app_text)
        changed_files.append(app_build.relative_to(root).as_posix())

    # --- Report ---
    updated = sum(1 for r in results if r.changed)
    checked = sum(1 for r in results if r.present)
    lines = [
        "### 依赖版本检查（Maven 元数据最新版）",
        "",
        "| 依赖 | 原版本 | 最新版本 | 结果 |",
        "| --- | --- | --- | --- |",
    ]
    for r in results:
        old = r.old if r.present else "-"
        new = r.new if r.present else "-"
        lines.append(f"| {r.name} | {old} | {new} | {r.status} |")
    lines += ["", f"共检查 {checked} 项依赖，其中 {updated} 项更新。"]
    if changed_files:
        lines.append("更新的文件：" + "、".join(f"`{p}`" for p in changed_files))
    else:
        lines.append("所有依赖已是最新，无需修改构建文件。")
    report = "\n".join(lines) + "\n"

    print(report)
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(report, encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main())
