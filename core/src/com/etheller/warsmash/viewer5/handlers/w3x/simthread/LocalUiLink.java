package com.etheller.warsmash.viewer5.handlers.w3x.simthread;

import java.util.function.Supplier;

import com.badlogic.gdx.math.Rectangle;
import com.etheller.warsmash.viewer5.handlers.w3x.camera.GameCameraManager;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.WarsmashUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CCameraField;

/** How the natives that reach the local interface do it: the game's own thread, so everything runs in place. */
public final class LocalUiLink {
	/** The local interface's state a script may read. */
	public interface View {
		float cameraField(CCameraField field);

		float targetX();

		float targetY();

		float targetZ();

		float eyeX();

		float eyeY();

		float eyeZ();

		float boundsX();

		float boundsY();

		float boundsWidth();

		float boundsHeight();

		/** Whether a script has set the rectangle the camera is kept in. */
		boolean boundsSet();

		int cameraType();

		boolean fieldControlledByInput(CCameraField field);

		boolean cineFilterDisplayed();
	}

	private final RenderCommands commands = new RenderCommands();
	private final WarsmashUI ui;
	private final View live = new LiveView();

	private LocalUiLink(final WarsmashUI ui) {
		this.ui = ui;
	}

	/** The link of a viewer. */
	public static LocalUiLink of(final Object viewer, final WarsmashUI ui) {
		return new LocalUiLink(ui);
	}

	/** For a game whose simulation runs on the render thread. */
	public static LocalUiLink direct(final WarsmashUI ui) {
		return new LocalUiLink(ui);
	}

	/** Work that only the render side may do, which the caller needs the result of. */
	public <T> T onRender(final String why, final Supplier<T> work) {
		return work.get();
	}

	public boolean isQueued() {
		return false;
	}

	/** An event for the render side; the game runs in one thread, so it runs at once. */
	public void send(final int code, final Runnable command) {
		command.run();
	}

	/** A command that changes what {@link #view} reports; the game runs in one thread, so it runs at once. */
	public void sendCamera(final Runnable command) {
		command.run();
	}

	/** As {@link #sendCamera(Runnable)}; the time the camera keeps moving for only matters across threads. */
	public void sendCamera(final Runnable command, final float movesForSeconds) {
		command.run();
	}

	/**
	 * A camera command that starts, changes or ends the shake. While {@code shaking} is true the camera keeps moving
	 * with no end set by time (only the script's own zero magnitude ends it), so across threads reads go to the render
	 * thread until a command with false; here it only matters that the game runs in one thread.
	 */
	public void sendCameraShake(final Runnable command, final boolean shaking) {
		command.run();
	}

	/** What a native reads of the interface: the interface itself. */
	public View view() {
		return this.live;
	}

	public RenderCommands commands() {
		return this.commands;
	}

	/** What a script may ask of this machine's keyboard, mouse and window: the devices themselves. */
	public LocalInputView input() {
		return LiveInputView.INSTANCE;
	}

	private final class LiveView implements View {
		private GameCameraManager camera() {
			return LocalUiLink.this.ui.getCameraManager();
		}

		@Override
		public float cameraField(final CCameraField field) {
			return camera().getField(field);
		}

		@Override
		public float targetX() {
			return camera().getNoisyTargetX();
		}

		@Override
		public float targetY() {
			return camera().getNoisyTargetY();
		}

		@Override
		public float targetZ() {
			return camera().getNoisyTargetZ();
		}

		@Override
		public float eyeX() {
			return camera().getEyeX();
		}

		@Override
		public float eyeY() {
			return camera().getEyeY();
		}

		@Override
		public float eyeZ() {
			return camera().getEyeZ();
		}

		@Override
		public float boundsX() {
			final Rectangle bounds = camera().getCameraBounds();
			return bounds == null ? 0 : bounds.getX();
		}

		@Override
		public float boundsY() {
			final Rectangle bounds = camera().getCameraBounds();
			return bounds == null ? 0 : bounds.getY();
		}

		@Override
		public float boundsWidth() {
			final Rectangle bounds = camera().getCameraBounds();
			return bounds == null ? 0 : bounds.getWidth();
		}

		@Override
		public float boundsHeight() {
			final Rectangle bounds = camera().getCameraBounds();
			return bounds == null ? 0 : bounds.getHeight();
		}

		@Override
		public boolean boundsSet() {
			return camera().getCameraBounds() != null;
		}

		@Override
		public int cameraType() {
			return camera().getCameraType();
		}

		@Override
		public boolean fieldControlledByInput(final CCameraField field) {
			return camera().isFieldControlledByInput(field);
		}

		@Override
		public boolean cineFilterDisplayed() {
			return LocalUiLink.this.ui.getCineFilter().isDisplayed();
		}
	}
}