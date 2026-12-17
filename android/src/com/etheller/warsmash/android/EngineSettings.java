package com.etheller.warsmash.android;

import android.content.Context;
import com.etheller.warsmash.input.touch.ControlScheme;

/** The engine settings of the current profile, in the private files and the configuration on Android. */
final class EngineSettings extends com.etheller.warsmash.launcher.EngineSettings {
	private final Context context;

	@Override
	public ControlScheme controlScheme(final ControlScheme fallback) {
		return new KxFeatures(context).resolve(super.controlScheme(fallback));
	}

	EngineSettings(final Context context) {
		super(Profiles.saves(context), GameCatalog.currentProfile(context), SkinCache.iniFile(context));
		this.context = context;
	}

	@Override
	public boolean mobile() {
		return true;
	}
}
