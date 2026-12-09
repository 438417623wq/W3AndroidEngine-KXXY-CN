package com.etheller.warsmash.launcher;

import java.io.File;

/**
 * Where the maps a LAN game sends are kept on this device. With a content folder chosen they go into its Maps/Custom,
 * where the custom game list shows them and an uninstall leaves them; without one, or when it cannot be written to,
 * they stay in the application's own storage.
 */
public final class LanMapStorage {
	/** Below the content folder's Maps/Custom, so that the list shows them with the player's own maps. */
	public static final String DOWNLOAD_FOLDER = CustomContent.IMPORT_FOLDER + "/Download";

	private LanMapStorage() {
	}

	/**
	 * @param contentFolder the player's content folder, or null when none is chosen
	 * @param privateMaps the Maps folder of the application's own storage
	 * @return the folder received maps are stored in
	 */
	public static File downloadDir(final File contentFolder, final File privateMaps) {
		if ((contentFolder != null) && CustomContent.ensureStructure(contentFolder)) {
			final File shared = new File(contentFolder, DOWNLOAD_FOLDER);
			if (ProfileStorage.writable(shared)) {
				return shared;
			}
		}
		final File own = new File(privateMaps, "Download");
		own.mkdirs();
		return own;
	}
}
