package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderDestructable;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CAllianceType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;

/**
 * What the interface needs to know of a unit or a tree that is shown on the screen (status bars, the cursor, what may
 * be selected, who controls it). Here the unit itself is asked; the build that runs the simulation on a thread of its
 * own answers the same questions from the frame being presented, so the interface code is the same in both.
 * <p>
 * Call {@link #unit} or {@link #destructable} first; it says whether there is anything to read and the other methods
 * then answer for that widget.
 */
final class UnitFrameView {
	private final War3MapViewer viewer;
	private RenderUnit liveUnit;
	private RenderWidget liveWidget;

	UnitFrameView(final War3MapViewer viewer) {
		this.viewer = viewer;
	}

	/** Whether the interface reads frames of the game rather than the units; it never does here. */
	boolean isFrameMode() {
		return false;
	}

	/** False when there is nothing to read for the unit. */
	boolean unit(final RenderUnit unit) {
		this.liveUnit = unit;
		this.liveWidget = unit;
		return true;
	}

	/** Any widget the interface shows a bar over; an item has no life to show. */
	boolean widget(final RenderWidget widget) {
		if (widget instanceof RenderUnit) {
			return unit((RenderUnit) widget);
		}
		this.liveUnit = null;
		this.liveWidget = widget;
		return true;
	}

	/** As {@link #unit} for a tree or other destructable. */
	boolean destructable(final RenderDestructable destructable) {
		this.liveUnit = null;
		this.liveWidget = destructable;
		return true;
	}

	boolean isDead() {
		return this.liveWidget.getSimulationWidget().isDead();
	}

	/** Hidden, or out of the local player's sight. */
	boolean isHiddenFromLocal() {
		final CUnit unit = this.liveUnit.getSimulationUnit();
		return unit.isHidden() || !unit.isVisible(this.viewer.simulation, this.viewer.getLocalPlayerIndex());
	}

	boolean isInvulnerable() {
		return this.liveWidget.getSimulationWidget().isInvulnerable();
	}

	/** Life as a fraction of the maximum. */
	float lifeRatio() {
		return this.liveWidget.getSimulationWidget().getLife() / this.liveWidget.getSimulationWidget().getMaxLife();
	}

	/** The unit's owner. */
	int ownerIndex() {
		return this.liveUnit.getSimulationUnit().getPlayerIndex();
	}

	/** A structure being built for the first time (not one that is upgrading). */
	boolean isRising() {
		return this.liveUnit.getSimulationUnit().isConstructing();
	}

	boolean isBuilding() {
		return this.liveUnit.getSimulationUnit().isBuilding();
	}

	/** The local player's ally (or the local player) as the targeting rules see it. */
	boolean isAllyOfLocal() {
		return this.liveUnit.getSimulationUnit().isUnitAlly(localPlayer());
	}

	/** The unit's type. */
	CUnitType unitType() {
		return this.liveUnit.getSimulationUnit().getUnitType();
	}

	/** A hero that is no illusion: the new hero bars are drawn for it. */
	boolean isHeroForBar() {
		final CUnit unit = this.liveUnit.getSimulationUnit();
		return unit.isHero() && !unit.isIllusion() && (unit.getHeroData() != null);
	}

	int heroLevel() {
		return this.liveUnit.getSimulationUnit().getHeroData().getHeroLevel();
	}

	boolean hasMana() {
		return (this.liveUnit != null) && (this.liveUnit.getSimulationUnit().getMaximumMana() > 0);
	}

	float manaRatio() {
		return this.liveUnit.getSimulationUnit().getMana() / this.liveUnit.getSimulationUnit().getMaximumMana();
	}

	/** Seen by the local player and not marked unselectable for them. */
	boolean isSelectableByLocal() {
		return this.liveWidget.isSelectable(this.viewer.simulation, this.viewer.getLocalPlayerIndex());
	}

	/** The local player cannot target the unit at all (Locust). */
	boolean isUntargetableByLocal() {
		return this.liveUnit.getSimulationUnit().isUntargetableBy(this.viewer.getLocalPlayerIndex());
	}

	/** The local player gives orders to the unit: it is theirs, or its owner shares control with them. */
	boolean isControlledByLocal() {
		final CUnit unit = this.liveUnit.getSimulationUnit();
		return (unit.getPlayerIndex() == this.viewer.getLocalPlayerIndex())
				|| sharesControlWithLocal(unit.getPlayerIndex());
	}

	/** The unit, or the player it is drawn as, shares control with the local player (the green selection cursor). */
	boolean isTeamControlShared() {
		final CUnit unit = this.liveUnit.getSimulationUnit();
		return sharesControlWithLocal(unit.getFakePlayerIndex()) || sharesControlWithLocal(unit.getPlayerIndex());
	}

	/** The local player is allied (passive) with the player the unit is drawn as. */
	boolean isTeamAllied() {
		return localPlayer().hasAlliance(this.liveUnit.getSimulationUnit().getFakePlayerIndex(),
				CAllianceType.PASSIVE);
	}

	private boolean sharesControlWithLocal(final int ownerIndex) {
		return this.viewer.simulation.getPlayer(ownerIndex).hasAlliance(this.viewer.getLocalPlayerIndex(),
				CAllianceType.SHARED_CONTROL);
	}

	private CPlayer localPlayer() {
		return this.viewer.simulation.getPlayer(this.viewer.getLocalPlayerIndex());
	}
}
