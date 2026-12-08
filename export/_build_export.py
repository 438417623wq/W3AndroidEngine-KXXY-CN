import argparse
import hashlib
import os
import shutil
import subprocess
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SNAPSHOT = os.path.join(ROOT, "export", "KXXY-controls-src-20261208")
parser = argparse.ArgumentParser(description="Export the control sources into a new directory and ZIP.")
parser.add_argument("output", help="new directory; the ZIP is written next to it")
OUT = os.path.abspath(parser.parse_args().output)

GROUPS = {
    "floating-ball": [
        "android/src/com/etheller/warsmash/android/RtsOverlay.java",
        "android/src/com/etheller/warsmash/android/RtsOverlaySettings.java",
        "android/src/com/etheller/warsmash/android/RtsHaptics.java",
        "android/src/com/etheller/warsmash/android/RtsIcons.java",
        "android/src/com/etheller/warsmash/android/RtsKeyView.java",
        "android/src/com/etheller/warsmash/android/RtsKeyEditor.java",
        "android/src/com/etheller/warsmash/android/RtsEditToolbar.java",
        "android/src/com/etheller/warsmash/android/RtsEditorWidgets.java",
        "android/src/com/etheller/warsmash/android/RtsIconPicker.java",
        "android/src/com/etheller/warsmash/android/RtsDialog.java",
        "android/src/com/etheller/warsmash/android/RtsLayoutDialogs.java",
        "android/src/com/etheller/warsmash/android/RtsLayoutTransfer.java",
        "core/src/com/etheller/warsmash/input/touch/RtsOverlayState.java",
    ],
    "rts": [
        "core/src/com/etheller/warsmash/input/touch/RtsTouchAdapter.java",
        "core/src/com/etheller/warsmash/input/touch/RtsGestureListener.java",
        "core/src/com/etheller/warsmash/input/touch/RtsKeyBinding.java",
        "core/src/com/etheller/warsmash/input/touch/RtsKeyCatalog.java",
        "core/src/com/etheller/warsmash/input/touch/RtsKeyLayout.java",
        "core/src/com/etheller/warsmash/input/touch/RtsKeySkin.java",
        "core/src/com/etheller/warsmash/input/touch/RtsLayoutBook.java",
        "core/src/com/etheller/warsmash/input/touch/RtsOverlayState.java",
    ],
    "moba": [
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUIMoba.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MobaControlAdapter.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUIMobile.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUIMobileShop.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MobileAimShape.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MobileButtonFeel.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MobileHealthBars.java",
    ],
    "rpg": [
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUIRpg.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/RpgControlAdapter.java",
        "core/src/com/etheller/warsmash/input/touch/RpgHudLayout.java",
        "android/src/com/etheller/warsmash/android/RpgLayoutEditorView.java",
    ],
    "shared": [
        "core/src/com/etheller/warsmash/input/touch/ControlScheme.java",
        "core/src/com/etheller/warsmash/input/touch/TouchSettings.java",
        "core/src/com/etheller/warsmash/input/touch/TouchInputRouter.java",
        "core/src/com/etheller/warsmash/input/touch/VirtualModifiers.java",
        "core/src/com/etheller/warsmash/input/touch/GestureRecognizer.java",
        "core/src/com/etheller/warsmash/input/touch/GestureListener.java",
        "core/src/com/etheller/warsmash/input/touch/PointerEvent.java",
        "core/src/com/etheller/warsmash/input/touch/TouchLayout.java",
        "core/src/com/etheller/warsmash/input/touch/TapOrders.java",
        "core/src/com/etheller/warsmash/input/touch/HeldTouchTarget.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUIInput.java",
        "core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/ControlGroupBar.java",
        "android/src/com/etheller/warsmash/android/AndroidLauncher.java",
        "android/src/com/etheller/warsmash/android/OptionsPage.java",
    ],
    "docs": [
        "docs/rts-touch.md",
        "docs/moba-controls.md",
        "docs/releases/20261208-control-isolation-sync.md",
        "docs/releases/20261207-moba-audit-fix.md",
        "docs/code-audit-20261207.md",
    ],
    "tests": [
        "core/test/com/etheller/warsmash/input/touch/ControlSchemeTest.java",
        "core/test/com/etheller/warsmash/input/touch/RtsKeyComboTest.java",
        "core/test/com/etheller/warsmash/input/touch/RtsKeyLayoutTest.java",
        "core/test/com/etheller/warsmash/input/touch/RpgHudLayoutTest.java",
        "core/test/com/etheller/warsmash/viewer5/handlers/w3x/ui/MobaControlAdapterTest.java",
        "core/test/com/etheller/warsmash/viewer5/handlers/w3x/ui/MobaFontOwnershipTest.java",
        "core/test/com/etheller/warsmash/viewer5/handlers/w3x/ui/RpgControlAdapterTest.java",
        "core/test/com/etheller/warsmash/viewer5/handlers/w3x/ui/ArenaModeIsolationTest.java",
    ],
}

zip_path = OUT + ".zip"
if os.path.lexists(OUT) or os.path.lexists(zip_path):
    parser.error("the output directory and ZIP must not already exist")
commit = subprocess.check_output(["git", "-C", ROOT, "rev-parse", "--short=8", "HEAD"], text=True).strip()
os.makedirs(OUT)
shutil.copy2(os.path.join(SNAPSHOT, "README.md"), OUT)
shutil.copy2(os.path.join(ROOT, "LICENSE"), OUT)

copied = {}
missing = []
for group, files in GROUPS.items():
    for rel in files:
        src = os.path.join(ROOT, rel.replace("/", os.sep))
        if not os.path.isfile(src):
            missing.append(rel)
            continue
        dst = os.path.join(OUT, rel.replace("/", os.sep))
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copy2(src, dst)
        with open(src, "rb") as fh:
            data = fh.read()
        lines = data.count(b"\n")
        copied.setdefault(group, []).append((rel, len(data), lines, hashlib.sha256(data).hexdigest()[:12]))

manifest = []
manifest.append("KXXY v0.5.888 控制层源码导出 — 2026-12-08")
manifest.append("源仓库: W3AndroidEngine-KXXY-CN  |  HEAD: " + commit)
manifest.append("")
total_files = 0
total_bytes = 0
for group in GROUPS:
    entries = copied.get(group, [])
    if not entries:
        continue
    manifest.append("== %s (%d 个文件) ==" % (group, len(entries)))
    for rel, size, lines, digest in entries:
        manifest.append("%7d 行 %9d B  %s  %s" % (lines, size, digest, rel))
        total_files += 1
        total_bytes += size
    manifest.append("")
manifest.append("合计: %d 个文件, %d 字节" % (total_files, total_bytes))
if missing:
    manifest.append("")
    manifest.append("缺失(未导出): " + ", ".join(missing))
with open(os.path.join(OUT, "MANIFEST.txt"), "w", encoding="utf-8") as fh:
    fh.write("\n".join(manifest) + "\n")

with zipfile.ZipFile(zip_path, "x", zipfile.ZIP_DEFLATED) as zf:
    for root_dir, _, names in os.walk(OUT):
        for name in names:
            full = os.path.join(root_dir, name)
            zf.write(full, os.path.relpath(full, OUT))
print("files=%d bytes=%d missing=%s" % (total_files, total_bytes, missing))
print("zip=%s (%d bytes)" % (zip_path, os.path.getsize(zip_path)))
