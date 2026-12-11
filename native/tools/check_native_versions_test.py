#!/usr/bin/env python3
"""Path coverage for the release version check, for the apps in this repo.
No git history required."""

import importlib.util
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = Path(__file__).with_name("check_native_versions.py")


def load():
    spec = importlib.util.spec_from_file_location("check_native_versions", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class Result:
    def __init__(self, stdout):
        self.stdout = stdout


def diff_of(changed):
    def run(args):
        paths = args[args.index("--") + 1 :]
        hits = [name for name in changed if any(name == path or name.startswith(path + "/") for path in paths)]
        return Result("\n".join(hits))

    return run


SHARED = {
    "native/gradle",
    "native/build.gradle.kts",
    "native/settings.gradle.kts",
    "native/gradle.properties",
    "native/tools",
    "native/buildSrc",
}


def main():
    mod = load()
    stems = sorted(p.stem for p in mod.VERSIONS.glob("*.properties"))
    if not stems:
        raise SystemExit("no native/versions/*.properties")
    gradle = diff_of(["native/gradle/libs.versions.toml"])
    tools = diff_of(["native/tools/example_catalog.py"])
    for stem in stems:
        paths = set(mod.source_paths(stem))
        missing = SHARED - paths
        if missing:
            raise SystemExit(f"{stem}: shared paths missing: {sorted(missing)}")
        for own in (f"native/android/{stem}", f"native/versions/{stem}.properties", "native/core"):
            if own not in paths:
                raise SystemExit(f"{stem} is not watching {own}: {sorted(paths)}")
        if not mod.app_changed("tag", stem, gradle):
            raise SystemExit(f"{stem} ignored a Gradle version catalog change")
        if not mod.app_changed("tag", stem, tools):
            raise SystemExit(f"{stem} ignored a native tool change")
        other = diff_of(["README.md"])
        if mod.app_changed("tag", stem, other):
            raise SystemExit(f"{stem} treated a README change as a source change")
    print("ok")


if __name__ == "__main__":
    main()
