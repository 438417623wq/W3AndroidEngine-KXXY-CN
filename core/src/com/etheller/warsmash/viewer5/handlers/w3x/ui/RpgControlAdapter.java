package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.RtsOverlayState;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;

/**
 * Host lifecycle and policy adapter for the fifth control scheme ({@link ControlScheme#RPG}). Keeps RPG completely
 * isolated from MOBA and RTS: resources, owned fonts and camera hooks are created on entry and released on exit.
 */
final class RpgControlAdapter {

	private final MeleeUI ui;
	private ControlScheme scheme;

	RpgControlAdapter(final MeleeUI ui) {
		this.ui = ui;
	}

	static boolean isEnabled() {
		final TouchInputRouter router = TouchInputRouter.installedRouter();
		return (router != null) && (router.scheme() == ControlScheme.RPG);
	}

	static boolean inputAllowed(final MeleeUI ui) {
		return ui.userControlEnabled && ui.userUIEnabled && !ui.isModalOpen();
	}

	static float panSpeed() {
		return RtsOverlayState.get().panSpeed();
	}

	static BitmapFont createFont(final MeleeUI ui, final float fdfSize) {
		// RPG rescales and disposes its own font; it must never borrow one from the shared interface cache.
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
			if (this.ui.commands != null) {
				this.ui.commands.cancelActiveCommand();
			}
			if (this.ui.input != null) {
				this.ui.input.cancelPointerDrag();
				this.ui.input.endTouchHover();
			}
		}
		close();
		this.scheme = next;
		if (next == ControlScheme.RPG) {
			this.ui.rpg = new MeleeUIRpg(this.ui);
			this.ui.war3MapViewer.setBeforeRenderHook(this::beforeRender);
		}
	}

	private void beforeRender() {
		if ((this.ui.rpg != null) && inputAllowed(this.ui)) {
			this.ui.getCameraManager().syncTargetControllerToFrame();
		}
	}

	void close() {
		if (this.ui.rpg != null) {
			this.ui.war3MapViewer.setBeforeRenderHook(null);
			this.ui.rpg.deactivate();
			this.ui.rpg.dispose();
			this.ui.rpg = null;
		}
		if ((this.ui.mobile == null) && (this.ui.isMobileLayout() || this.ui.mobileConsoleHidden)) {
			this.ui.resetMobileLayout();
		}
		this.scheme = null;
	}
}
