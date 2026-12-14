package com.etheller.warsmash.android;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import android.content.SharedPreferences;
import com.etheller.warsmash.launcher.CustomContent;
import com.etheller.warsmash.launcher.LauncherKeys;
import com.etheller.warsmash.launcher.MapLibrary;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import com.etheller.warsmash.launcher.LauncherImages;
import com.etheller.warsmash.launcher.MapListCache;
import com.etheller.warsmash.launcher.Profiles;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.util.ArgbImage;

/** The launcher's catalog on Android: the private files, the cache folder and answers on the main thread. */
final class GameCatalog extends com.etheller.warsmash.launcher.GameCatalog {
	GameCatalog(final Context context, final DataTable ini, final String dataKey) {
		this(context.getApplicationContext(), ini, dataKey, new Handler(Looper.getMainLooper()));
	}

	private GameCatalog(final Context context, final DataTable ini, final String dataKey, final Handler main) {
		super(ini, dataKey, com.etheller.warsmash.android.Profiles.saves(context), () -> currentProfile(context),
				mapListFile(context), main::post);
		shareMaps(context);
	}

	static void shareMaps(final Context context) {
		final SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(LauncherKeys.PREFERENCES,
				Context.MODE_PRIVATE);
		MapListCache.setShared(mapListFile(context), ini -> prefs.getStringSet(removedKey(ini), Collections.emptySet()));
	}

	// A first import adds a custom source. Keep built-in removals scoped to the game data across that change.
	static String removedKey(final DataTable ini) {
		return "removedMapsV1:" + CustomContent.gameSourcesKey(ini.get("DataSources"));
	}

	static void restoreImport(final SharedPreferences prefs, final DataTable ini, final String path) {
		final String key = removedKey(ini);
		final Set<String> removed = new HashSet<>(prefs.getStringSet(key, Collections.emptySet()));
		if (removed.remove(MapLibrary.pathKey(path))) { prefs.edit().putStringSet(key, removed).apply(); }
	}

	/** The custom game list kept for the same game data; the engine's own menu reads this file, too. */
	static File mapListFile(final Context context) {
		return new File(new File(context.getCacheDir(), "catalog"), "maps.txt");
	}

	/** The engine's current player profile, as its menu chose it (the engine's preferences). */
	static String currentProfile(final Context context) {
		return currentProfile(
				new AndroidStore(context.getSharedPreferences(Profiles.ENGINE_PREFERENCES, Context.MODE_PRIVATE)));
	}

	/** A picture of the game data as a bitmap; null stays null. */
	static Bitmap bitmap(final ArgbImage image) {
		if (image == null) {
			return null;
		}
		final Bitmap bitmap = Bitmap.createBitmap(image.getWidth(), image.getHeight(), Bitmap.Config.ARGB_8888);
		// setPixels takes straight colours and multiplies them by alpha as bitmaps keep them.
		bitmap.setPixels(LauncherImages.pixels(image), 0, image.getWidth(), 0, 0, image.getWidth(),
				image.getHeight());
		return bitmap;
	}
}
