package com.etheller.warsmash.launcher;

import java.io.File;

import com.nikoltu.w3prep.W3Packer;

/**
 * The pointer a CASC game is used through: the data folder holds only "w3-package.txt" (kind=pointer) with where the
 * player's game is and what it held when checked, and the engine reads the game in place. Reading a pointer needs no
 * game file but the game's ".build.info", so a launch can ask what became of the game at once.
 */
public final class GamePointer {
	/** What a launch finds at a data folder. */
	public enum State {
		/** The folder is not a pointer. */
		NOT_A_POINTER,
		/** The game is where the pointer says, as it was checked. */
		OK,
		/** The game's launcher updated the game since: check it again and write the pointer again. */
		UPDATED,
		/** The game folder is gone or holds no game: back to the import screen. */
		MOVED,
		/** The pointer cannot be read: back to the import screen. */
		BROKEN
	}

	private GamePointer() {
	}

	/** The cheap check at each launch. */
	public static State check(final File dataFolder) {
		final DataManifest manifest = DataManifest.read(dataFolder);
		if ((manifest == null) || !manifest.isPointer()) {
			return State.NOT_A_POINTER;
		}
		if (manifest.location.isEmpty()) {
			return State.BROKEN;
		}
		switch (W3Packer.checkPointer(dataFolder.toPath())) {
		case OK:
			return State.OK;
		case UPDATED:
			return State.UPDATED;
		case MOVED:
			return State.MOVED;
		default:
			return State.BROKEN;
		}
	}

	/** The folder the pointer names, or null when the folder is not a pointer. */
	public static File location(final File dataFolder) {
		if (dataFolder == null) {
			return null;
		}
		final DataManifest manifest = DataManifest.read(dataFolder);
		if ((manifest == null) || !manifest.isPointer() || manifest.location.isEmpty()) {
			return null;
		}
		return new File(manifest.location);
	}

	/** The folder the engine reads game files from: the game a pointer names, else the folder itself. */
	public static File resolve(final File dataFolder) {
		final File location = location(dataFolder);
		return location == null ? dataFolder : location;
	}
}
