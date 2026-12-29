#!/usr/bin/env python3
"""Verify signed fsh.apk against the source tree and reference DEX."""
import hashlib
import pathlib
import subprocess
import sys
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
TOOLS = ROOT / "tools"
BUILD = TOOLS / ".build"
FINAL = ROOT / "fsh.apk"
WADB = TOOLS / "wadb/classes2.dex"
REF = TOOLS / "reference/rooter.dex"
JARS = [TOOLS / "lib" / n for n in (
    "baksmali-2.5.2.jar", "dexlib2-2.5.2.jar", "util-2.5.2.jar",
    "guava-33.4.6-jre.jar", "jcommander-1.78.jar")]
CLASSPATH = ";".join(str(j) for j in JARS) if sys.platform == "win32" else ":".join(str(j) for j in JARS)


def build_tools():
    props = {}
    lp = ROOT / "local.properties"
    if lp.is_file():
        for line in lp.read_text(encoding="utf-8").splitlines():
            if "=" in line and not line.strip().startswith("#"):
                k, v = line.split("=", 1)
                props[k.strip()] = v.strip().replace("\\:", ":")
    sdk = props.get("sdk.dir") or __import__("os").environ.get("ANDROID_HOME") or __import__("os").environ.get("ANDROID_SDK_ROOT")
    if not sdk:
        raise SystemExit("Set sdk.dir in local.properties or ANDROID_HOME")
    bt = pathlib.Path(sdk) / "build-tools"
    versions = sorted(bt.iterdir(), key=lambda p: p.name, reverse=True)
    for v in versions:
        apksigner = v / ("apksigner.bat" if sys.platform == "win32" else "apksigner")
        aapt = v / ("aapt.exe" if sys.platform == "win32" else "aapt")
        if apksigner.is_file():
            return apksigner, aapt
    raise SystemExit("build-tools not found")


def chunks(data):
    off = 8
    while off + 8 <= len(data):
        ln = int.from_bytes(data[off:off + 4], "big")
        yield data[off + 4:off + 8], data[off + 8:off + 8 + ln]
        off += 12 + ln


def assert_achromatic(png):
    import zlib
    idat = b""
    w = h = ct = 0
    for tag, payload in chunks(png):
        if tag == b"IHDR":
            w = int.from_bytes(payload[:4], "big")
            h = int.from_bytes(payload[4:8], "big")
            ct = payload[9]
        elif tag == b"IDAT":
            idat += payload
    assert ct in (0, 2, 4, 6), ct
    bpp = {0: 1, 2: 3, 4: 2, 6: 4}[ct]
    stride = w * bpp
    raw = zlib.decompress(idat)
    prev = bytearray(stride)
    cur = bytearray(stride)
    for y in range(h):
        row = y * (stride + 1)
        f = raw[row]
        for i in range(stride):
            x = raw[row + 1 + i]
            a = cur[i - bpp] if i >= bpp else 0
            b = prev[i]
            c = prev[i - bpp] if i >= bpp else 0
            if f == 0:
                v = x
            elif f == 1:
                v = x + a
            elif f == 2:
                v = x + b
            elif f == 3:
                v = x + ((a + b) >> 1)
            elif f == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                v = x + (a if pa <= pb and pa <= pc else (b if pb <= pc else c))
            else:
                raise AssertionError(f)
            cur[i] = v & 0xff
        if bpp >= 3:
            for i in range(0, stride, bpp):
                assert cur[i] == cur[i + 1] == cur[i + 2], "chroma pixel"
        prev, cur = cur, bytearray(stride)


def rooter_flow(dex_bytes, tag):
    dex_path = BUILD / (tag + ".dex")
    out_dir = BUILD / (tag + "_smali")
    dex_path.write_bytes(dex_bytes)
    dis = subprocess.run(["java", "-cp", CLASSPATH, "org.jf.baksmali.Main", "d",
                          str(dex_path), "-o", str(out_dir)], capture_output=True, text=True)
    if dis.returncode != 0:
        raise RuntimeError(f"baksmali failed on {tag}: {dis.stderr}")
    text = (out_dir / "lol/stripes/groot/Rooter.smali").read_text(encoding="utf-8", errors="replace")
    a = text.index(".method private static flow")
    b = text.index(".end method", a)
    lines = []
    in_ann = False
    for line in text[a:b].splitlines():
        t = line.strip()
        if t.startswith(".annotation"):
            in_ann = True
            continue
        if t.startswith(".end annotation"):
            in_ann = False
            continue
        if in_ann or not t or t.startswith((".line", ".locals", ".parameter", ".prologue", ".registers", ":")):
            continue
        t = t.replace("Groot", "fsh")
        t = t.replace("Rooter$AlreadyRoot;-><init>(Llol/stripes/groot/Rooter$AlreadyRoot-IA;)V",
                      "Rooter$AlreadyRoot;-><init>(I)V")
        t = t.replace("Rooter$Warn;-><init>(Llol/stripes/groot/Rooter$Warn-IA;)V",
                      "Rooter$Warn;-><init>(I)V")
        lines.append(t)
    return lines


def main():
    assert FINAL.is_file(), FINAL
    apksigner, aapt = build_tools()
    zf = zipfile.ZipFile(FINAL)
    main_assets = ROOT / "app/src/main/assets"
    jni = ROOT / "app/src/main/jniLibs/arm64-v8a"

    checked = 0
    for p in sorted(main_assets.rglob("*")):
        if p.is_file() and (p.relative_to(main_assets).as_posix().startswith("vault/")
                            or p.relative_to(main_assets).as_posix() == "pvm.bin"):
            name = "assets/" + p.relative_to(main_assets).as_posix()
            assert zf.read(name) == p.read_bytes(), name
            checked += 1
    for p in sorted(jni.glob("*.so")):
        name = "lib/arm64-v8a/" + p.name
        assert zf.read(name) == p.read_bytes(), name
        checked += 1
    print("byte-identical assets/natives:", checked)

    assert zf.read("classes2.dex") == WADB.read_bytes(), "classes2.dex mismatch"
    print("classes2.dex exact:", len(WADB.read_bytes()), hashlib.sha256(WADB.read_bytes()).hexdigest())

    for n in ("classes.dex", "classes2.dex"):
        d = zf.read(n)
        assert d[:4] == b"dex\n" and d[4:7] == b"039" and len(d) == int.from_bytes(d[32:36], "little")
        print(n, "dex 039,", len(d), "bytes")

    xmltree = subprocess.run([str(aapt), "dump", "xmltree", str(FINAL), "AndroidManifest.xml"],
                             capture_output=True, text=True).stdout
    assert "android:extractNativeLibs(0x010104ea)=(type 0x12)0xffffffff" in xmltree
    assert "android:debuggable" not in xmltree
    for req in ["android.permission.QUERY_ALL_PACKAGES", "android.permission.INTERNET",
                "android.permission.RECEIVE_BOOT_COMPLETED", "android.permission.WRITE_SECURE_SETTINGS",
                "android.permission.SYSTEM_ALERT_WINDOW", "com.oculus.supportedDevices"]:
        assert req in xmltree, req
    print("manifest flags/permissions OK")

    so = zf.read("lib/arm64-v8a/libgroot_jni.so")
    assert b"Java_lol_stripes_groot_Native_pairingCodeOk" in so
    assert b"Java_lol_stripes_groot_Native_shellRun" in so
    print("JNI symbols verified")

    png_count = 0
    for n in zf.namelist():
        if n.endswith(".png"):
            assert_achromatic(zf.read(n))
            png_count += 1
    print("achromatic PNG entries:", png_count)

    BUILD.mkdir(exist_ok=True)
    ref_lines = rooter_flow(REF.read_bytes(), "ref")
    final_lines = rooter_flow(zf.read("classes.dex"), "final")
    assert ref_lines == final_lines, "Rooter.flow parity failed"
    assert sum(".catch" in l for l in final_lines) == 17
    print("Rooter.flow exact reference parity:", len(final_lines), "lines, 17 catch handlers")

    check = subprocess.run([str(apksigner), "verify", "--verbose", str(FINAL)],
                           capture_output=True, text=True)
    assert check.returncode == 0, check.stdout + check.stderr
    assert "Verified using v3 scheme (APK Signature Scheme v3): true" in check.stdout
    print("v3 signing verified")
    print("FINAL SHA-256:", hashlib.sha256(FINAL.read_bytes()).hexdigest(), "size:", FINAL.stat().st_size)


if __name__ == "__main__":
    main()
