package com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.SimThreadGuard;

/**
 * A command card icon that is read the first time it is shown. The game knows icons for every ability, unit and
 * upgrade in the data, but a game only ever shows a few of them; reading them all made starting a game seconds
 * slower on phones.
 */
public final class IconTexture {
	private final GameUI gameUI;
	private final String path;
	private volatile Texture texture;
	private volatile boolean loaded;
	private volatile int loadedRevision;

	public IconTexture(final GameUI gameUI, final String path) {
		this.gameUI = gameUI;
		this.path = path;
	}

	public String getPath() {
		return this.path;
	}

	/** Headless tests have no graphics context to guard; a real game only uploads on its GL thread. */
	public static boolean onGlThread() {
		return (Gdx.graphics == null) || SimThreadGuard.onGlThread();
	}

	public Texture get() {
		if (this.path.isEmpty()) {
			return null;
		}
		final int revision = this.gameUI.iconTextureRevision();
		if (this.loaded && (revision == this.loadedRevision)) {
			return this.texture;
		}
		if (!onGlThread()) {
			// A model or panel read from the simulation thread: no GL context here, so the texture is loaded on the
			// render thread's next read instead of being uploaded invalid and cached.
			return null;
		}
		synchronized (this) {
			if (this.loaded && (revision == this.loadedRevision)) {
				return this.texture;
			}
			Texture texture = this.gameUI.loadIconTexture(this.path);
			if ((texture == null) && !this.path.isEmpty()) {
				// Reforged campaign maps point units at versioned icons (BTNPriestV0.blp) that only the HD
				// package has; the classic package keeps the same picture under the plain name.
				final String unversioned = unversioned(this.path);
				if (unversioned != null) {
					texture = this.gameUI.loadIconTexture(unversioned);
				}
			}
			this.texture = texture;
			this.loaded = true;
			this.loadedRevision = revision;
			return texture;
		}
	}

	static String unversioned(final String path) {
		final int dotIndex = path.lastIndexOf('.');
		final int end = dotIndex == -1 ? path.length() : dotIndex;
		if ((end >= 2) && (path.charAt(end - 2) == 'V') && Character.isDigit(path.charAt(end - 1))) {
			return path.substring(0, end - 2) + path.substring(end);
		}
		return null;
	}
}
