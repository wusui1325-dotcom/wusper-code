#!/usr/bin/env python3
"""
Downloads and bundles a complete self-contained ARM64 Linux coding toolchain
from Alpine Linux v3.20 (aarch64) into app/src/main/jniLibs/arm64-v8a/lib*.so
so Android 10-16 SELinux permits native execution directly from nativeLibraryDir:
  - libbusybox.so  (static aarch64 BusyBox 1.36)
  - libldmusl.so   (Alpine musl aarch64 dynamic loader)
  - libnode.so     (Node.js v20.15 + all patched lib*.so deps)
  - libjq.so       (jq 1.7 + libonig)
  - librg.so       (ripgrep 14.1 + libpcre2 + libgcc_s)
"""
import io
import os
import pathlib
import re
import shutil
import subprocess
import sys
import tarfile
import urllib.request

ALPINE_BASE = "https://dl-cdn.alpinelinux.org/alpine/v3.20"
OUT_DIR = pathlib.Path("app/src/main/jniLibs/arm64-v8a")
WORK_DIR = pathlib.Path("/tmp/wusper_alpine_arm64")

ROOT_PACKAGES = [
    "busybox-static",
    "musl",
    "nodejs",
    "jq",
    "ripgrep",
]


def fetch_bytes(url: str) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": "WusperCode-CI/1.0"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()


def load_apk_index():
    pkgs = {}
    provides = {}
    for repo in ("main", "community"):
        raw = fetch_bytes(f"{ALPINE_BASE}/{repo}/aarch64/APKINDEX.tar.gz")
        with tarfile.open(fileobj=io.BytesIO(raw), mode="r:gz") as tf:
            idx = tf.extractfile("APKINDEX").read().decode("utf-8", errors="ignore")
        for block in idx.split("\n\n"):
            info = {}
            for line in block.splitlines():
                if ":" in line:
                    k, v = line.split(":", 1)
                    info[k] = v
            name = info.get("P")
            ver = info.get("V")
            if not name or not ver:
                continue
            entry = {
                "name": name,
                "version": ver,
                "repo": repo,
                "deps": info.get("D", "").split(),
                "provides": info.get("p", "").split(),
            }
            pkgs[name] = entry
            for prov in entry["provides"]:
                key = prov.split("=")[0]
                provides.setdefault(key, name)
    return pkgs, provides


def resolve_closure(root_names, pkgs, provides):
    resolved = {}
    queue = list(root_names)
    while queue:
        item = queue.pop(0)
        key = item.split("=")[0].split(">")[0].split("<")[0]
        if key.startswith("/") or key == "ca-certificates":
            continue
        pkg_name = key if key in pkgs else provides.get(key)
        if not pkg_name or pkg_name in resolved:
            continue
        entry = pkgs[pkg_name]
        resolved[pkg_name] = entry
        for dep in entry["deps"]:
            if dep.startswith("so:"):
                queue.append(dep)
    return resolved


def normalize_so_name(soname: str) -> str:
    """
    Android PackageManager ONLY extracts files matching `lib*.so` (strictly ending in `.so`)
    into nativeLibraryDir. Convert `libfoo.so.1.2` -> `libfoo_1_2.so`.
    """
    if soname == "libc.musl-aarch64.so.1" or soname == "ld-musl-aarch64.so.1":
        return "libldmusl.so"
    if soname.endswith(".so") and soname.startswith("lib"):
        return soname
    m = re.match(r"^(lib[^.]+)\.so\.(.+)$", soname)
    if m:
        base = m.group(1)
        ver = re.sub(r"[^A-Za-z0-9]", "_", m.group(2))
        return f"{base}_{ver}.so"
    clean = re.sub(r"[^A-Za-z0-9_]", "_", soname)
    if not clean.startswith("lib"):
        clean = "lib" + clean
    if not clean.endswith(".so"):
        clean += ".so"
    return clean


def main():
    if WORK_DIR.exists():
        shutil.rmtree(WORK_DIR)
    WORK_DIR.mkdir(parents=True, exist_ok=True)
    OUT_DIR.mkdir(parents=True, exist_ok=True)

    print("Fetching Alpine v3.20 aarch64 package index...")
    pkgs, provides = load_apk_index()
    closure = resolve_closure(ROOT_PACKAGES, pkgs, provides)
    print(f"Resolved {len(closure)} packages: {', '.join(sorted(closure.keys()))}")

    root_fs = WORK_DIR / "rootfs"
    root_fs.mkdir(parents=True, exist_ok=True)

    for name, entry in sorted(closure.items()):
        url = f"{ALPINE_BASE}/{entry['repo']}/aarch64/{name}-{entry['version']}.apk"
        print(f"  Downloading {name}-{entry['version']}...")
        data = fetch_bytes(url)
        # Alpine .apk is concatenated gzip streams; tarfile with r:* reads the data member cleanly or use tar CLI
        apk_file = WORK_DIR / f"{name}.apk"
        apk_file.write_bytes(data)
        subprocess.run(["tar", "-xzf", str(apk_file), "-C", str(root_fs)], check=False, stderr=subprocess.DEVNULL)

    # 1. Copy static BusyBox
    bb_src = root_fs / "bin" / "busybox.static"
    assert bb_src.exists(), "busybox.static not found!"
    shutil.copy2(bb_src, OUT_DIR / "libbusybox.so")

    # 2. Copy musl dynamic loader
    ld_candidates = list((root_fs / "lib").glob("ld-musl-aarch64.so*"))
    assert ld_candidates, "ld-musl-aarch64.so not found!"
    shutil.copy2(ld_candidates[0].resolve(), OUT_DIR / "libldmusl.so")

    # 3. Copy main binaries (node, jq, rg)
    bin_map = {
        root_fs / "usr" / "bin" / "node": OUT_DIR / "libnode.so",
        root_fs / "usr" / "bin" / "jq": OUT_DIR / "libjq.so",
        root_fs / "usr" / "bin" / "rg": OUT_DIR / "librg.so",
    }
    for src, dst in bin_map.items():
        assert src.exists(), f"Binary missing: {src}"
        shutil.copy2(src.resolve(), dst)

    # 4. Collect all shared libraries from /lib and /usr/lib and rename to Android-extractable lib*.so
    soname_map = {
        "libc.musl-aarch64.so.1": "libldmusl.so",
        "ld-musl-aarch64.so.1": "libldmusl.so",
    }
    for lib_dir in (root_fs / "lib", root_fs / "usr" / "lib"):
        if not lib_dir.exists():
            continue
        for item in sorted(lib_dir.iterdir()):
            if ".so" not in item.name:
                continue
            if item.name.startswith("ld-musl") or item.name.startswith("libc.musl"):
                continue
            target_real = item.resolve()
            if not target_real.is_file():
                continue
            new_name = normalize_so_name(item.name)
            soname_map[item.name] = new_name
            dst = OUT_DIR / new_name
            if not dst.exists():
                shutil.copy2(target_real, dst)

    # 5. Patch DT_NEEDED and DT_SONAME on all non-static ELF files using patchelf
    for so_file in sorted(OUT_DIR.glob("lib*.so")):
        os.chmod(so_file, 0o755)
        if so_file.name in ("libbusybox.so", "libldmusl.so"):
            continue
        out = subprocess.run(["patchelf", "--print-needed", str(so_file)], capture_output=True, text=True)
        if out.returncode != 0:
            continue
        needed = [l.strip() for l in out.stdout.splitlines() if l.strip()]
        cmd = ["patchelf"]
        changed = False
        for dep in needed:
            mapped = soname_map.get(dep) or normalize_so_name(dep)
            if mapped != dep and (OUT_DIR / mapped).exists():
                cmd += ["--replace-needed", dep, mapped]
                changed = True
        if changed:
            cmd.append(str(so_file))
            subprocess.run(cmd, check=True)
        # Also set SONAME to match filename so ld-musl resolves cleanly
        if so_file.name not in ("libnode.so", "libjq.so", "librg.so"):
            subprocess.run(["patchelf", "--set-soname", so_file.name, str(so_file)], check=False)

    # 6. Verify every bundled binary is strictly ARM aarch64!
    total_mb = 0.0
    for so_file in sorted(OUT_DIR.glob("lib*.so")):
        sz = so_file.stat().st_size / (1024 * 1024)
        total_mb += sz
        ftype = subprocess.check_output(["file", str(so_file)], text=True).strip()
        assert "ARM aarch64" in ftype, f"NON-ARM64 BINARY DETECTED: {ftype}"
        print(f"  OK {so_file.name:28s} {sz:6.2f} MB")
    print(f"Bundled {len(list(OUT_DIR.glob('lib*.so')))} ARM64 libraries/binaries ({total_mb:.1f} MB total).")


if __name__ == "__main__":
    main()
