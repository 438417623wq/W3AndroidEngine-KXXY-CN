package com.etheller.warsmash.input.touch;

import java.util.function.Consumer;

/**
 * The touch target of a game whose simulation may make its steps on a thread of its own. What reads or changes the
 * game's units (their abilities, what a target accepts, the selection and its orders) runs inside the hold, while no
 * step runs; what only looks at the interface, the camera or the frame on screen goes straight through, as some of it
 * is asked on every pointer move.
 */
public final class HeldTouchTarget implements TouchTarget {
	private final TouchTarget game;
	private final Consumer<Runnable> hold;

	/**
	 * @param hold runs the action while the simulation makes no step; it may be entered again from inside the action
	 */
	public HeldTouchTarget(final TouchTarget game, final Consumer<Runnable> hold) {
		this.game = game;
		this.hold = hold;
	}

	@Override
	public PointKind pointKindAt(final int screenX, final int screenY) {
		final PointKind[] kind = new PointKind[1];
		this.hold.accept(() -> kind[0] = this.game.pointKindAt(screenX, screenY));
		return kind[0];
	}

	@Override
	public int selectionRoles() {
		final int[] roles = new int[1];
		this.hold.accept(() -> roles[0] = this.game.selectionRoles());
		return roles[0];
	}

	@Override
	public boolean isOwnOrderTargetAt(final int screenX, final int screenY) {
		final boolean[] target = new boolean[1];
		this.hold.accept(() -> target[0] = this.game.isOwnOrderTargetAt(screenX, screenY));
		return target[0];
	}

	@Override
	public boolean isOverMinimap(final int screenX, final int screenY) {
		return this.game.isOverMinimap(screenX, screenY);
	}

	@Override
	public int autoSelectionCapabilities() {
		final int[] caps = new int[1];
		this.hold.accept(() -> caps[0] = this.game.autoSelectionCapabilities());
		return caps[0];
	}

	@Override
	public AutoMouseResolver.TargetKind autoTargetKindAt(final int screenX, final int screenY) {
		final AutoMouseResolver.TargetKind[] kind = new AutoMouseResolver.TargetKind[1];
		this.hold.accept(() -> kind[0] = this.game.autoTargetKindAt(screenX, screenY));
		return kind[0];
	}

	@Override
	public void attackMoveAt(final int screenX, final int screenY) {
		this.hold.accept(() -> this.game.attackMoveAt(screenX, screenY));
	}

	@Override
	public void selectControlGroupSlot(final int slot) {
		this.hold.accept(() -> this.game.selectControlGroupSlot(slot));
	}

	@Override
	public void assignControlGroupSlot(final int slot, final boolean add) {
		this.hold.accept(() -> this.game.assignControlGroupSlot(slot, add));
	}

	@Override
	public void dragControlGroupSlot(final int slot, final int screenX, final int screenY, final boolean drop) {
		this.hold.accept(() -> this.game.dragControlGroupSlot(slot, screenX, screenY, drop));
	}

	@Override
	public boolean hasOrderableSelection() {
		return this.game.hasOrderableSelection();
	}

	@Override
	public boolean isOverClickableUi(final int screenX, final int screenY) {
		return this.game.isOverClickableUi(screenX, screenY);
	}

	@Override
	public boolean isOverInventorySlot(final int screenX, final int screenY) {
		return this.game.isOverInventorySlot(screenX, screenY);
	}

	@Override
	public int inventorySlotAt(final int screenX, final int screenY) {
		return this.game.inventorySlotAt(screenX, screenY);
	}

	@Override
	public boolean isCarryingItem() {
		return this.game.isCarryingItem();
	}

	@Override
	public void cancelCarriedItem() {
		this.game.cancelCarriedItem();
	}

	@Override
	public boolean isOverInterface(final int screenX, final int screenY) {
		return this.game.isOverInterface(screenX, screenY);
	}

	@Override
	public boolean isOverAutocastButton(final int screenX, final int screenY) {
		return this.game.isOverAutocastButton(screenX, screenY);
	}

	@Override
	public boolean hasActiveCommand() {
		return this.game.hasActiveCommand();
	}

	@Override
	public boolean isPlacingBuilding() {
		return this.game.isPlacingBuilding();
	}

	@Override
	public boolean screenToWorld(final int screenX, final int screenY, final float[] out) {
		return this.game.screenToWorld(screenX, screenY, out);
	}

	@Override
	public void worldToScreen(final float[] world, final float[] out) {
		this.game.worldToScreen(world, out);
	}

	@Override
	public int touchOverlaySlotAt(final int screenX, final int screenY) {
		return this.game.touchOverlaySlotAt(screenX, screenY);
	}

	@Override
	public void cancelPointerDrag() {
		this.game.cancelPointerDrag();
	}

	@Override
	public void controlSchemeChanged(final ControlScheme scheme) {
		this.game.controlSchemeChanged(scheme);
	}

	@Override
	public boolean mobileControlPointer(final int pointerId, final int action, final float x, final float y) {
		// The on-screen controls give orders and read the selection, as touchStick does, so they run inside the hold.
		final boolean[] taken = new boolean[1];
		this.hold.accept(() -> taken[0] = this.game.mobileControlPointer(pointerId, action, x, y));
		return taken[0];
	}

	@Override
	public void endTouchHover() {
		this.game.endTouchHover();
	}

	@Override
	public boolean skipCinematic() {
		return this.game.skipCinematic();
	}

	@Override
	public boolean touchScrollBounds(final float[] out) {
		return this.game.touchScrollBounds(out);
	}

	@Override
	public void touchScroll(final float right, final float up) {
		this.game.touchScroll(right, up);
	}

	@Override
	public void touchStick(final float right, final float up, final boolean held) {
		this.hold.accept(() -> this.game.touchStick(right, up, held));
	}

	@Override
	public boolean touchRing(final float[] out) {
		return this.game.touchRing(out);
	}

	@Override
	public boolean touchCameraAwayFromHero() {
		return this.game.touchCameraAwayFromHero();
	}

	@Override
	public void touchCenterOnHero() {
		this.hold.accept(this.game::touchCenterOnHero);
	}

	@Override
	public int touchArenaSlotAt(final int screenX, final int screenY) {
		return this.game.touchArenaSlotAt(screenX, screenY);
	}

	@Override
	public void touchArenaHold(final int slot) {
		this.game.touchArenaHold(slot);
	}

	@Override
	public boolean touchSelectArenaHero() {
		final boolean[] selected = new boolean[1];
		this.hold.accept(() -> selected[0] = this.game.touchSelectArenaHero());
		return selected[0];
	}

	@Override
	public void touchArenaTap(final int slot) {
		this.hold.accept(() -> this.game.touchArenaTap(slot));
	}

	@Override
	public boolean touchArenaHud(final PointerEvent.Action action, final int pointerId, final float screenX,
			final float screenY, final long timeMillis) {
		final boolean[] taken = new boolean[1];
		this.hold.accept(() -> taken[0] = this.game.touchArenaHud(action, pointerId, screenX, screenY, timeMillis));
		return taken[0];
	}

	@Override
	public boolean touchClearSelection() {
		final boolean[] cleared = new boolean[1];
		this.hold.accept(() -> cleared[0] = this.game.touchClearSelection());
		return cleared[0];
	}

	@Override
	public boolean touchItemPickup(final PointerEvent.Action action, final int pointerId, final float screenX,
			final float screenY) {
		final boolean[] taken = new boolean[1];
		this.hold.accept(() -> taken[0] = this.game.touchItemPickup(action, pointerId, screenX, screenY));
		return taken[0];
	}
}
