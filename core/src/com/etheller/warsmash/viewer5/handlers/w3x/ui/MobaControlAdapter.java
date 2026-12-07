package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;

/** Host integration for the pinned upstream MOBA controls. Keep local policy here when updating those files. */
final class MobaControlAdapter {

	private final MeleeUI ui;
	private ControlScheme scheme;

	MobaControlAdapter(final MeleeUI ui) {
		this.ui = ui;
	}

	static boolean isEnabled() {
		final TouchInputRouter router = TouchInputRouter.installedRouter();
		return (router != null) && (router.scheme() == ControlScheme.MOBA);
	}

	static boolean inputAllowed(final MeleeUI ui) {
		return ui.userControlEnabled && ui.userUIEnabled && !ui.isModalOpen();
	}

	static String word(final MeleeUI ui, final String key, final String english) {
		return ui.rootFrame.smashString("SMASH_MOBA_" + key, english);
	}

	static float panSpeed() {
		return RtsOverlayState.get().panSpeed();
	}

	static BitmapFont createFont(final MeleeUI ui, final float fdfSize) {
		// MOBA rescales and disposes its font; it must never own one from the interface's shared cache.
		return ui.rootFrame.generateOwnedFont(fdfSize);
	}

	static boolean isShown(final MeleeUI ui, final RenderUnit unit) {
		return unit.isShownToLocalPlayer(ui.war3MapViewer);
	}

	void changeScheme(final ControlScheme next) {
		if (this.scheme == next) {
			return;
		}
		if (this.scheme != null) {
			this.ui.commands.cancelActiveCommand();
			this.ui.input.cancelPointerDrag();
			this.ui.input.endTouchHover();
		}
		close();
		this.scheme = next;
		if (next == ControlScheme.MOBA) {
			this.ui.moba = new MeleeUIMoba(this.ui);
			this.ui.mobile = new MeleeUIMobile(this.ui, this.ui.moba);
			this.ui.war3MapViewer.setBeforeRenderHook(this::beforeRender);
		}
	}

	private void beforeRender() {
		if ((this.ui.mobile != null) && inputAllowed(this.ui)) {
			this.ui.getCameraManager().syncTargetControllerToFrame();
		}
	}

	void close() {
		if (this.ui.mobile != null) {
			this.ui.war3MapViewer.setBeforeRenderHook(null);
			this.ui.mobile.deactivate();
			this.ui.mobile.dispose();
			this.ui.mobile = null;
			this.ui.moba.deactivate();
			this.ui.moba = null;
		}
		if ((this.ui.rpg == null) && (this.ui.isMobileLayout() || this.ui.mobileConsoleHidden)) {
			this.ui.resetMobileLayout();
		}
		this.scheme = null;
	}
}
