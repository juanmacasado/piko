#!/usr/bin/env python3
"""Fork-only guard run by mount-release.yml before building.

On a mount install the stock manifest stays registered, so every extension component that a NewX
patch adds to the manifest must also be hosted by MountComponents, and every intent that starts
one must go through it. This fork lets upstream's "unsupportedOnMount" patches run on mounts, so
a component upstream adds later would break silently there. This script fails instead:

- a manifest component declared by the NewX patches or the forked library that is not in HOSTED;
- a Java file that builds an explicit intent for an extension class without using MountComponents.
  Explicit intents for other apps are not affected by mounts and pass.

When it fails, route the new component through MountComponents (see FORK.md), then add it here.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else ".")

HOSTED = {
    "app.morphe.extension.newx.settings.NewXSettingsActivity",
    "app.morphe.extension.newx.misc.NewXCrashCopyReceiver",
    "app.morphe.extension.crimera.downloader.FolderPickerActivity",
    "app.morphe.extension.crimera.downloader.RetryReceiver",
    "app.morphe.extension.crimera.downloader.CancelReceiver",
    "app.morphe.extension.crimera.downloader.DeleteReceiver",
}

PATCH_DIRS = [
    "patches/src/main/kotlin/app/crimera/patches/newx",
    "piko-patches-library-lib/src/main/kotlin",
]
EXTENSION_DIRS = [
    "extensions/newx/src/main/java",
    "piko-patches-library-lib/extension/src/main/java",
]

COMPONENT_TAG = re.compile(r'(appendChild\(\s*"(activity|receiver|service|provider)"|ManifestComponent\()')
EXTENSION_CLASS = re.compile(r'"(app\.morphe\.extension\.[A-Za-z0-9_.$]+)"')
# An explicit intent for an extension component: a class literal, or a name in the extension
# package. Intents for other apps (a package name held in a variable, another app's class name)
# are not affected by mounts and are left alone.
EXPLICIT_INTENT = re.compile(
    r'new (?:[A-Za-z0-9_]+\.)*Intent\([^;]*?\b[A-Z][A-Za-z0-9_]*\.class\s*\)'
    r'|\.setClass\([^;]*?\.class\b'
    r'|(?:\.setClassName|\.setComponent|new (?:[A-Za-z0-9_]+\.)*ComponentName)\([^;]*?'
    r'(?:\b[A-Z][A-Za-z0-9_]*\.class\b|"app\.morphe\.extension\.)'
)

problems = []

for directory in PATCH_DIRS:
    for path in sorted((ROOT / directory).rglob("*.kt")):
        text = path.read_text(encoding="utf-8")
        if not COMPONENT_TAG.search(text):
            continue
        for name in EXTENSION_CLASS.findall(text):
            # Only names that look like classes, not packages or descriptors of other kinds.
            if name.rsplit(".", 1)[-1][:1].isupper() and name not in HOSTED:
                problems.append(f"{path.relative_to(ROOT)}: manifest component {name} is not hosted on mounts")

for directory in EXTENSION_DIRS:
    for path in sorted((ROOT / directory).rglob("*.java")):
        if path.name == "MountComponents.java":
            continue
        text = path.read_text(encoding="utf-8")
        if EXPLICIT_INTENT.search(text) and "MountComponents" not in text:
            problems.append(f"{path.relative_to(ROOT)}: explicit intent without MountComponents")

if problems:
    print("Mount guard failed. Upstream added something that needs hosting on mount installs:")
    for problem in problems:
        print(f"  - {problem}")
    sys.exit(1)
print(f"Mount guard passed: {len(HOSTED)} hosted components, no unrouted explicit intents.")
