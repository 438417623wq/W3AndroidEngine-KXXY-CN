package com.etheller.warsmash.android;

import java.io.File;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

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
		this.context = context;
		shareMaps(context);
	}

	private final java.util.Map<String, java.util.List<java.util.function.Consumer<Campaigns>>> pending = new java.util.HashMap<>();
	final android.util.LruCache<String, Bitmap> thumbnails = new android.util.LruCache<>(48);
	private final Context context;
	private String edition;
	private long revision;
	@Override public void setEdition(String value) {
		super.setEdition(value);
		if (!java.util.Objects.equals(edition, value)) thumbnails.evictAll();
		edition = value;
		revision++;
	}

	// Called on the main thread. Only the profile and story pages share requests without custom data.
	void story(java.util.function.Consumer<Campaigns> done) {
		String profile = currentProfile(context);
		String key = revision + ":" + edition + ":" + profile;
		java.util.List<java.util.function.Consumer<Campaigns>> readers = pending.get(key);
		if (readers != null) {
			readers.add(done);
			return;
		}
		java.util.List<java.util.function.Consumer<Campaigns>> callbacks = new java.util.ArrayList<>();
		callbacks.add(done);
		pending.put(key, callbacks);
		long requested = revision;
		campaignList(false, null, () -> true, result -> {
			pending.remove(key);
			for (java.util.function.Consumer<Campaigns> reader : callbacks) reader.accept(requested == revision && java.util.Objects.equals(profile, currentProfile(context)) ? result : null);
		});
	}

	static void shareMaps(final Context context) {
		MapListCache.setShared(mapListFile(context));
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
		bitmap.setPixels(image.getPixels(), 0, image.getWidth(), 0, 0, image.getWidth(),
				image.getHeight());
		return bitmap;
	}
}
