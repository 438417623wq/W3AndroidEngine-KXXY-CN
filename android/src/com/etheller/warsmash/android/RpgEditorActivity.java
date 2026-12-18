package com.etheller.warsmash.android;

import android.app.Activity;
import android.os.Bundle;
import com.etheller.warsmash.input.touch.RpgHudLayout;
import com.etheller.warsmash.input.touch.RtsOverlayState;

public final class RpgEditorActivity extends Activity {
	private RtsOverlaySettings settings;

	@Override protected void onCreate(Bundle saved) {
		super.onCreate(saved);
		KxFeatures features = new KxFeatures(this);
		if (!features.enabled(KxFeatures.Item.RPG_EDITOR)) {
			finish();
			return;
		}
		features.installRuntime();
		settings = new RtsOverlaySettings(this);
		RtsOverlayState state = RtsOverlayState.get();
		settings.loadInto(state);
		BackCallbacks.register(this, this::finish);
		RpgLayoutEditorView editor = new RpgLayoutEditorView(this, state.rpgLayout(), new RpgLayoutEditorView.Callback() {
			@Override public void onLayoutChanged(RpgHudLayout layout) { }
			@Override public void onEditorClosed(RpgHudLayout layout) { finish(); }
		});
		editor.setBackgroundColor(0xFF12232B);
		setContentView(editor);
	}

	@Override protected void onResume() {
		super.onResume();
		SystemBars.hide(getWindow().getDecorView());
	}

	@Override protected void onPause() {
		if (settings != null) settings.saveRpgEditor(RtsOverlayState.get());
		super.onPause();
	}
}
