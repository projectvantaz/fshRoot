# fsh

Monochrome Android root manager for Meta Quest 3S / Quest 3 (Horizon OS), rebuilt from the
original Groot application with a distinct fish identity, animated splash, sound, and
automatic Wireless ADB pairing (mDNS/WADB + six-digit code).

- Package: `dev.fsh.app`
- Java namespace: `lol.stripes.groot` (kept so `libgroot_jni.so` JNI symbols resolve unchanged)
- minSdk 29 / targetSdk 34 / compileSdk 35, `arm64-v8a` only
- Strict black-and-white UI; status is conveyed by icon, border weight, and text, never hue.

## Layout

```
app/
  src/main/java/lol/stripes/groot/   Java sources (UI, rooting, WADB wrapper, vault, PVM)
  src/main/res/                      monochrome drawables, layout resources, click/music audio
  src/main/assets/vault/             protected root payloads (p1 = Quest 3S, p2 = Quest 3)
  src/main/assets/fsh_logo/          38 animated monochrome PNG frames
  src/main/jniLibs/arm64-v8a/        libgroot_core.so, libgroot_jni.so
  libs/wadb-stubs.jar                compile-only API surface for classes2.dex
  src/test/java/.../FshPortTest.java 13 unit invariants
tools/
  PatchRooter.java                   splices exact reference Rooter bytecode into classes.dex
  reference/rooter.dex               exact Rooter class from the working reference DEX
  wadb/classes2.dex                  exact WADB bytecode (54 classes) injected as classes2.dex
  lib/                               dexlib2 / baksmali / guava (Apache 2.0)
  build.py                           full build, DEX splice, injection, signing, verification
  verify.py                          parity, signing, JNI, and achromatic asset checks
```

## Why the post-build DEX step exists

The Java sources were reconstructed from DEX. Jadx misreconstructed exception ranges in
`Rooter.flow`, which caused root to fail/crash after pressing Root. The build therefore
replaces the entire compiled `Llol/stripes/groot/Rooter;` class in `classes.dex` with the
exact reference DEX bytecode (only user-facing `"Groot"` strings are rebranded to `"fsh"`,
and two R8 synthetic inner constructors are remapped to javac's `(I)V`), then injects the
exact WADB bytecode as `classes2.dex` before signing.

## Build

1. Install Android SDK with `platform-tools` (35), `build-tools` (35.0.0), and platform 35.
2. Copy `local.properties.example` to `local.properties` and set `sdk.dir` plus your release
   keystore values (`fsh.storeFile`, `fsh.storePassword`, `fsh.keyAlias`, `fsh.keyPassword`).
   Never commit `local.properties` or the `.jks` file.
3. Run one command:

```powershell
python tools/build.py
```

That runs `gradlew test assembleRelease`, splices the reference `Rooter` DEX, injects
`classes2.dex`, signs with `apksigner` (v3), and runs `tools/verify.py`. Output: `fsh.apk`
at the repository root.

On Linux/macOS, `python3 tools/build.py` works the same way.

## First launch

On first launch, fsh opens `https://discord.gg/MKMrgryAuA` once while normal startup
continues. Pairing uses Wireless debugging -> Pair device with pairing code (six digits);
no `host:port` input is required.

## Licenses

Third-party notices live in `app/src/main/assets/licenses/` and `tools/lib/LICENSES.md`.
