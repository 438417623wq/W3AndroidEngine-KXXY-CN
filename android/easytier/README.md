# EasyTier network library (online hall)

`arm64-v8a/libeasytier_ffi.so` and `arm64-v8a/libeasytier_android_jni.so` are EasyTier's prebuilt Android libraries,
taken unmodified from the MCTier project's `MCTier-Android/app/src/main/jniLibs/arm64-v8a/` folder:

- EasyTier: https://github.com/EasyTier/EasyTier, baseline v2.6.0 plus the patches published by MCTier in
  `patches/easytier-2.6.0-mctier-android.patch`
- MCTier: https://github.com/pmh1314520/MCTier (source-available, non-commercial; its own license does not cover these
  libraries)

They are LGPL-3.0. The license text is in [`../licenses/EasyTier-LGPL-3.0.txt`](../licenses/EasyTier-LGPL-3.0.txt).
The exact source, including the Android JNI and FFI crates the libraries were built from, is the EasyTier repository plus
the patch above, so anyone may rebuild or replace the libraries as LGPL-3.0 requires.

The Java side is `com.easytier.jni.EasyTierJNI`, whose class and method names the libraries resolve by name, and
`com.etheller.warsmash.android.tunnel.*`.

Only 64-bit ARM phones carry the hall. Other ABI devices show that the hall is unavailable and keep the game's own Wi-Fi
LAN play.
