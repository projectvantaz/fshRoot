# Bundled build libraries

All libraries in this directory are used only by `tools/PatchRooter.java`, `tools/build.py`,
and `tools/verify.py` at build time. None are shipped inside `fsh.apk`.

- `dexlib2-2.5.2.jar` — smali/dexlib2 (Apache License 2.0)
- `baksmali-2.5.2.jar` — smali/dexlib2 (Apache License 2.0)
- `util-2.5.2.jar` — smali/dexlib2 (Apache License 2.0)
- `guava-33.4.6-jre.jar` — Google Guava (Apache License 2.0)
- `jcommander-1.78.jar` — JCommander (Apache License 2.0)

Upstream: https://github.com/google/smali, https://github.com/google/guava,
and https://github.com/cbeust/jcommander
