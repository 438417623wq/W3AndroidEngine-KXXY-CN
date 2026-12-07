package com.etheller.warsmash.viewer5.gl;

import com.badlogic.gdx.graphics.GL20;

/**
 * The blend, face culling and depth state that the drawing of a world's models sets before every layer and effect.
 * While a scene draws its models ({@link #begin}) a state already in place is not set again: each call into the driver
 * costs a native call from the render thread, and consecutive layers mostly ask for what is there. Everything that
 * sets these states while it runs must go through here or call {@link #forget} when it is done; outside a
 * {@link #begin} and {@link #end} pair the calls go straight to GL.
 */
public final class DrawState {
	private static final int UNKNOWN = -1;
	/** With the property set, every state that is not set again is checked against what GL holds. */
	private static final boolean VERIFY = System.getProperty("warsmash.drawstate.verify") != null;
	private static final java.nio.IntBuffer verifyInts = VERIFY
			? java.nio.ByteBuffer.allocateDirect(64).order(java.nio.ByteOrder.nativeOrder()).asIntBuffer()
			: null;
	private static int mismatches;
	private static long verified;

	private static boolean tracking;
	private static int blend = UNKNOWN;
	private static int cullFace = UNKNOWN;
	private static int depthTest = UNKNOWN;
	private static int depthMask = UNKNOWN;
	private static int blendSrc = UNKNOWN;
	private static int blendDst = UNKNOWN;

	private DrawState() {
	}

	/** Nothing is known of the state any more, as something else set it. */
	public static void forget() {
		blend = UNKNOWN;
		cullFace = UNKNOWN;
		depthTest = UNKNOWN;
		depthMask = UNKNOWN;
		blendSrc = UNKNOWN;
		blendDst = UNKNOWN;
	}

	public static boolean isTracking() {
		return tracking;
	}

	public static void begin() {
		forget();
		tracking = true;
	}

	public static void end() {
		tracking = false;
		forget();
	}

	private static void verify(final String what, final boolean expected, final boolean actual) {
		if ((++verified % 200000) == 0) {
			System.err.println("DrawState verified " + verified + " times, " + mismatches + " mismatches");
		}
		if ((expected != actual) && (mismatches++ < 50)) {
			System.err.println("DrawState mismatch: " + what + " expected " + expected + " but GL has " + actual);
		}
	}

	private static int glInt(final GL20 gl, final int name) {
		verifyInts.clear();
		gl.glGetIntegerv(name, verifyInts);
		return verifyInts.get(0);
	}

	public static void blend(final GL20 gl, final boolean on) {
		final int value = on ? 1 : 0;
		if (tracking) {
			if (blend == value) {
				if (VERIFY) {
					verify("blend", on, glInt(gl, 0x0BE2) != 0);
				}
				return;
			}
			blend = value;
		}
		if (on) {
			gl.glEnable(GL20.GL_BLEND);
		}
		else {
			gl.glDisable(GL20.GL_BLEND);
		}
	}

	public static void blendFunc(final GL20 gl, final int src, final int dst) {
		if (tracking) {
			if ((blendSrc == src) && (blendDst == dst)) {
				if (VERIFY) {
					verify("blend source " + src, true, glInt(gl, 0x80C9) == src);
					verify("blend destination " + dst, true, glInt(gl, 0x80C8) == dst);
				}
				return;
			}
			blendSrc = src;
			blendDst = dst;
		}
		gl.glBlendFunc(src, dst);
	}

	public static void cullFace(final GL20 gl, final boolean on) {
		final int value = on ? 1 : 0;
		if (tracking) {
			if (cullFace == value) {
				if (VERIFY) {
					verify("cull face", on, gl.glIsEnabled(GL20.GL_CULL_FACE));
				}
				return;
			}
			cullFace = value;
		}
		if (on) {
			gl.glEnable(GL20.GL_CULL_FACE);
		}
		else {
			gl.glDisable(GL20.GL_CULL_FACE);
		}
	}

	public static void depthTest(final GL20 gl, final boolean on) {
		final int value = on ? 1 : 0;
		if (tracking) {
			if (depthTest == value) {
				if (VERIFY) {
					verify("depth test", on, gl.glIsEnabled(GL20.GL_DEPTH_TEST));
				}
				return;
			}
			depthTest = value;
		}
		if (on) {
			gl.glEnable(GL20.GL_DEPTH_TEST);
		}
		else {
			gl.glDisable(GL20.GL_DEPTH_TEST);
		}
	}

	public static void depthMask(final GL20 gl, final boolean on) {
		final int value = on ? 1 : 0;
		if (tracking) {
			if (depthMask == value) {
				if (VERIFY) {
					verify("depth mask", on, glInt(gl, 0x0B72) != 0);
				}
				return;
			}
			depthMask = value;
		}
		gl.glDepthMask(on);
	}
}
