package com.easytier.jni;

import android.util.Log;

/**
 * The JNI surface of EasyTier's Android build: the native library finds these methods by the name of this class, so it
 * keeps EasyTier's own package and class name. The library is LGPL-3.0; its source is EasyTier's
 * {@code easytier-contrib/easytier-android-jni} and {@code easytier-contrib/easytier-ffi} crates.
 */
public final class EasyTierJNI {
	private static final String TAG = "EasyTierJNI";

	private static final String LOAD_ERROR;
	private static final boolean AVAILABLE;

	static {
		String error = null;
		boolean loaded = false;
		try {
			System.loadLibrary("easytier_ffi");
			System.loadLibrary("easytier_android_jni");
			loaded = true;
		}
		catch (final Throwable e) {
			error = e.getClass().getSimpleName() + ": " + e.getMessage();
			Log.e(TAG, "The EasyTier native libraries cannot be loaded", e);
		}
		LOAD_ERROR = error;
		AVAILABLE = loaded;
	}

	private EasyTierJNI() {
	}

	/** The native libraries only ship for 64-bit ARM; other devices play on their own Wi-Fi as before. */
	public static boolean available() {
		return AVAILABLE;
	}

	public static String loadError() {
		return LOAD_ERROR;
	}

	public static native int setTunFd(String instanceName, int fd);

	public static native int parseConfig(String config);

	public static native int runNetworkInstance(String config);

	public static native int retainNetworkInstance(String[] instanceNames);

	public static native String collectNetworkInfos(int maxLength);

	public static native String getLastError();

	/** Stops every instance this process started, which is what closing the hall needs. */
	public static int stopAllInstances() {
		return AVAILABLE ? retainNetworkInstance(null) : 0;
	}
}
