#!/usr/bin/env python3
"""Build fsh from source: Gradle -> exact Rooter DEX splice -> WADB inject -> sign -> verify."""
import hashlib
import pathlib
import shutil
import subprocess
import sys
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
TOOLS = ROOT / "tools"
BUILD = TOOLS / ".build"
UNSIGNED = ROOT / "app/build/outputs/apk/release/app-release-unsigned.apk"
WADB = TOOLS / "wadb/classes2.dex"
REF = TOOLS / "reference/rooter.dex"
OUT = ROOT / "fsh.apk"

JARS = [
    TOOLS / "lib/dexlib2-2.5.2.jar",
    TOOLS / "lib/util-2.5.2.jar",
    TOOLS / "lib/guava-33.4.6-jre.jar",
]
CLASSPATH = ";".join(str(j) for j in JARS) if sys.platform == "win32" else ":".join(str(j) for j in JARS)


def read_local_props():
    props = {}
    path = ROOT / "local.properties"
    if path.is_file():
        for line in path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if not line or line.startswith(("#", "!")) or "=" not in line:
                continue
            k, v = line.split("=", 1)
            props[k.strip()] = v.strip().replace("\\:", ":").replace("\\\\", "\\")
    return props


def find_build_tools(props):
    sdk = props.get("sdk.dir") or os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not sdk:
        raise SystemExit("Set sdk.dir in local.properties or ANDROID_HOME")
    bt = pathlib.Path(sdk) / "build-tools"
    if not bt.is_dir():
        raise SystemExit(f"No build-tools in {bt}")
    versions = sorted(bt.iterdir(), key=lambda p: p.name, reverse=True)
    for v in versions:
        exe = "apksigner.bat" if sys.platform == "win32" else "apksigner"
        if (v / exe).is_file():
            return v / exe, v / ("aapt.exe" if sys.platform == "win32" else "aapt")
    raise SystemExit("apksigner not found in build-tools")


import os  # noqa: E402


def run(cmd, **kwargs):
    print("+", " ".join(str(c) for c in cmd), flush=True)
    subprocess.run([str(c) for c in cmd], check=True, **kwargs)


def main():
    props = read_local_props()
    apksigner, aapt = find_build_tools(props)
    gradlew = ROOT / ("gradlew.bat" if sys.platform == "win32" else "gradlew")

    run([gradlew, "test", "assembleRelease", "--no-daemon"], cwd=ROOT)
    assert UNSIGNED.is_file(), UNSIGNED

    BUILD.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(UNSIGNED) as z:
        (BUILD / "ours.dex").write_bytes(z.read("classes.dex"))

    classes_dir = BUILD / "classes"
    classes_dir.mkdir(exist_ok=True)
    run(["javac", "-cp", CLASSPATH, "-d", classes_dir, TOOLS / "PatchRooter.java"])
    dex_cp = str(classes_dir) + (";" if sys.platform == "win32" else ":") + CLASSPATH
    run(["java", "-cp", dex_cp, "PatchRooter",
         BUILD / "ours.dex", REF, WADB, BUILD / "patched.dex"])

    staged = BUILD / "fsh-staged.apk"
    with zipfile.ZipFile(UNSIGNED, "r") as src, zipfile.ZipFile(staged, "w") as dst:
        for info in src.infolist():
            data = (BUILD / "patched.dex").read_bytes() if info.filename == "classes.dex" else src.read(info.filename)
            zi = zipfile.ZipInfo(info.filename, date_time=info.date_time)
            zi.compress_type = info.compress_type
            zi.external_attr = info.external_attr
            zi.create_system = info.create_system
            dst.writestr(zi, data)
            if info.filename == "classes.dex":
                z2 = zipfile.ZipInfo("classes2.dex", date_time=info.date_time)
                z2.compress_type = zipfile.ZIP_DEFLATED
                z2.external_attr = info.external_attr
                z2.create_system = info.create_system
                dst.writestr(z2, WADB.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)

    store = props.get("fsh.storeFile")
    if not store:
        raise SystemExit("Add fsh.storeFile / fsh.storePassword / fsh.keyAlias / fsh.keyPassword to local.properties")
    run([apksigner, "sign",
         "--ks", store,
         "--ks-pass", "pass:" + props.get("fsh.storePassword", ""),
         "--key-pass", "pass:" + props.get("fsh.keyPassword", ""),
         "--ks-key-alias", props.get("fsh.keyAlias", "fsh"),
         "--v1-signing-enabled", "true",
         "--v2-signing-enabled", "true",
         "--v3-signing-enabled", "true",
         "--out", OUT, staged])

    print("signed:", OUT, OUT.stat().st_size, hashlib.sha256(OUT.read_bytes()).hexdigest())
    run([sys.executable, TOOLS / "verify.py"])


if __name__ == "__main__":
    main()
