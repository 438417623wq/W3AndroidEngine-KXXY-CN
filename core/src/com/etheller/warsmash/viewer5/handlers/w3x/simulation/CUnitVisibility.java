package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

import java.util.List;
import java.util.Set;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid.MovementType;
import com.etheller.warsmash.viewer5.handlers.w3x.environment.PathingGrid;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CAreaTargetVisibility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.CTargetType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.CUnitAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CAllianceType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CMapControl;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.vision.CPlayerFogOfWar;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CFogState;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.unit.StateModBuff;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.unit.StateModBuffType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.AbilityTargetCheckReceiver;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.CommandStringErrorKeys;

/**
 * Who can see and target a unit, and what a unit sees.
 */
final class CUnitVisibility {
	private CUnitVisibility() {
	}

	static boolean canBeTargetedBy(final CUnit self, final CSimulation simulation, final CUnit source,
			final Set<CTargetType> targetsAllowed, final AbilityTargetCheckReceiver<CWidget> receiver) {
		return canBeTargetedBy(self, simulation, source, true, targetsAllowed, receiver);
	}

	static boolean canBeTargetedBy(final CUnit self, final CSimulation simulation, final CUnit source, final boolean targeted,
			final Set<CTargetType> targetsAllowed, final AbilityTargetCheckReceiver<CWidget> receiver) {
		return canBeTargetedBy(self, simulation, source, targeted, targetsAllowed, receiver, simulation.isScriptOrder());
	}

	static boolean canBeTargetedBy(final CUnit self, final CSimulation simulation, final CUnit source, final boolean targeted,
			final Set<CTargetType> targetsAllowed, final AbilityTargetCheckReceiver<CWidget> receiver,
			final boolean throughFog) {
		// Measured: "friend" alone does not name the caster (Lightning Shield: "friend,enemy,neutral"); "self" does,
		// and "ally" and "player" cover it.
		final boolean friendWithoutSelf = targetsAllowed.contains(CTargetType.FRIEND)
				&& !targetsAllowed.contains(CTargetType.ALLIES) && !targetsAllowed.contains(CTargetType.PLAYERUNITS);
		if ((self == source) && !targetsAllowed.contains(CTargetType.SELF)
				&& (targetsAllowed.contains(CTargetType.NOTSELF) || friendWithoutSelf)) {
			receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_SELF);
			return false;
		}
		// "player" alone means own units only; with "ally", "neutral" or "enemy" (Mass Teleport) it is one of the
		// alternatives that the alliance checks below weigh.
		if (targetsAllowed.contains(CTargetType.PLAYERUNITS) && (source.getPlayerIndex() != self.getPlayerIndex())
				&& !targetsAllowed.contains(CTargetType.ALLIES) && !targetsAllowed.contains(CTargetType.FRIEND)
				&& !targetsAllowed.contains(CTargetType.NEUTRAL) && !targetsAllowed.contains(CTargetType.ENEMIES)) {
			receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_ONE_OF_YOUR_OWN_UNITS);
			return false;
		}
		if (targetsAllowed.contains(CTargetType.NON_MAGIC_IMMUNE) && self.isMagicImmune()) {
			receiver.targetCheckFailed(CommandStringErrorKeys.THAT_UNIT_IS_IMMUNE_TO_MAGIC);
			return false;
		}
		if (self.isLimitedMagicImmune() && targetsAllowed.contains(CTargetType.NON_MAGIC_IMMUNE)
				&& !targetsAllowed.contains(CTargetType.LIMITED_MAGIC_IMMUNE)) {
			receiver.targetCheckFailed(CommandStringErrorKeys.THAT_UNIT_IS_IMMUNE_TO_MAGIC);
			return false;
		}
		// Measured: script attack orders may target a unit hidden only by the fog of war.
		final boolean fogOnly = throughFog && (self.visibility.invisLevels == 0);
		if (targeted && ((!fogOnly && !isVisible(self, simulation, source.getPlayerIndex()))
				|| (self.visibility.untargetablePlayers & (1 << source.getPlayerIndex())) != 0)) {
			receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_UNIT_WITH_THIS_ACTION);
			return false;
		}
		if (self.blocked.repairBlocked && targetsAllowed.contains(CTargetType.REPAIRABLE)) {
			if (self.hasUniqueFlag("b_Frozen")) {
				receiver.targetCheckFailed(CommandStringErrorKeys.TARGET_BUILDING_HAS_BEEN_FROZEN);
			} else if (self.hasUniqueFlag("b_LFire")) {
				receiver.targetCheckFailed(CommandStringErrorKeys.TARGET_BUILDING_HAS_LIQUID_FIRE);
			} else {
				receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_THIS_UNIT);
			}
			return false;
		}
		if (targetsAllowed.containsAll(self.targetedAs) || (!targetsAllowed.contains(CTargetType.GROUND)
				&& !targetsAllowed.contains(CTargetType.STRUCTURE) && !targetsAllowed.contains(CTargetType.AIR))) {
			final int sourcePlayerIndex = source.getPlayerIndex();
			final CPlayer sourcePlayer = simulation.getPlayer(sourcePlayerIndex);
			// "ally" and "player" name friendly targets too; the flags are alternatives, as in "friend".
			final boolean friendAllowed = targetsAllowed.contains(CTargetType.FRIEND)
					|| targetsAllowed.contains(CTargetType.ALLIES) || targetsAllowed.contains(CTargetType.PLAYERUNITS);
			if (!targetsAllowed.contains(CTargetType.ENEMIES)
					|| !sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.PASSIVE)
					|| (friendAllowed
							&& sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.SHARED_SPELLS))
					|| (targetsAllowed.contains(CTargetType.NEUTRAL)
							&& !sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.SHARED_SPELLS))) {
				if (!friendAllowed
						|| sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.SHARED_SPELLS)
						|| (targetsAllowed.contains(CTargetType.ENEMIES)
								&& !sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.PASSIVE))
						|| (targetsAllowed.contains(CTargetType.NEUTRAL)
								&& sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.PASSIVE))) {
					if (!targetsAllowed.contains(CTargetType.NEUTRAL)
							|| (sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.PASSIVE)
									&& !sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.SHARED_SPELLS))
							|| (targetsAllowed.contains(CTargetType.ENEMIES)
									&& !sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.PASSIVE))
							|| (friendAllowed
									&& sourcePlayer.hasAlliance(self.fakePlayerIndex, CAllianceType.SHARED_SPELLS))) {
						// Measured on 1.29: a set naming both of an excluding pair ("mechanical,organic", "hero,nonhero")
						// allows both, like "ancient,nonancient".
						final boolean anyMechanicalness = targetsAllowed.contains(CTargetType.MECHANICAL)
								&& targetsAllowed.contains(CTargetType.ORGANIC);
						if (anyMechanicalness || !targetsAllowed.contains(CTargetType.MECHANICAL)
								|| self.classifications.contains(CUnitClassification.MECHANICAL)) {
							if (anyMechanicalness || !targetsAllowed.contains(CTargetType.ORGANIC)
									|| !self.classifications.contains(CUnitClassification.MECHANICAL)) {
								// "ancient,nonancient" (Finger of Death) allows both, like the alliance flags.
								final boolean anyAncientness = targetsAllowed.contains(CTargetType.ANCIENT)
										&& targetsAllowed.contains(CTargetType.NONANCIENT);
								if (anyAncientness || !targetsAllowed.contains(CTargetType.ANCIENT)
										|| self.classifications.contains(CUnitClassification.ANCIENT)) {
									if (anyAncientness || !targetsAllowed.contains(CTargetType.NONANCIENT)
											|| !self.classifications.contains(CUnitClassification.ANCIENT)) {
										final boolean invulnerable = self.isInvulnerable();
										if ((!invulnerable && (targetsAllowed.contains(CTargetType.VULNERABLE)
												|| !targetsAllowed.contains(CTargetType.INVULNERABLE)))
												|| (invulnerable
														&& targetsAllowed.contains(CTargetType.INVULNERABLE))) {
											final boolean anyHeroness = targetsAllowed.contains(CTargetType.HERO)
													&& targetsAllowed.contains(CTargetType.NONHERO);
											if (anyHeroness || !targetsAllowed.contains(CTargetType.HERO)
													|| (self.getHeroData() != null)) {
												if (anyHeroness || !targetsAllowed.contains(CTargetType.NONHERO)
														|| (self.getHeroData() == null)) {
													if (self.isDead()) {
														if (self.isRaisable() && self.isDecays() && self.isUsableCorpse()) {
															if (targetsAllowed.contains(CTargetType.DEAD)) {
																return true;
															} else {
																receiver.targetCheckFailed(
																		CommandStringErrorKeys.TARGET_MUST_BE_LIVING);
															}
														} else {
															receiver.targetCheckFailed(
																	CommandStringErrorKeys.MUST_TARGET_A_UNIT_WITH_THIS_ACTION);
														}
													} else {
														if (!targetsAllowed.contains(CTargetType.DEAD)
																|| targetsAllowed.contains(CTargetType.ALIVE)) {
															return true;
														} else {
															receiver.targetCheckFailed(
																	CommandStringErrorKeys.MUST_TARGET_A_CORPSE);
														}
													}
												} else {
													receiver.targetCheckFailed(
															CommandStringErrorKeys.UNABLE_TO_TARGET_HEROES);
												}
											} else {
												receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_HERO);
											}
										} else {
											if (invulnerable) {
												receiver.targetCheckFailed(
														CommandStringErrorKeys.THAT_TARGET_IS_INVULNERABLE);
											} else {
												receiver.targetCheckFailed(
														CommandStringErrorKeys.UNABLE_TO_TARGET_THIS_UNIT);
											}
										}
									} else {
										receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_ANCIENTS);
									}
								} else {
									receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_AN_ANCIENT);
								}
							} else {
								receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_ORGANIC_UNITS);
							}
						} else {
							receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_ORGANIC_UNITS);
						}
					} else {
						receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_NEUTRAL_UNIT);
					}
				} else {
					receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_FRIENDLY_UNIT);
				}
			} else {
				receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_AN_ENEMY_UNIT);
			}
		} else {
			if (self.targetedAs.contains(CTargetType.GROUND) && !targetsAllowed.contains(CTargetType.GROUND)) {
				receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_GROUND_UNITS);
			} else if (self.targetedAs.contains(CTargetType.STRUCTURE)
					&& !targetsAllowed.contains(CTargetType.STRUCTURE)) {
				receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_BUILDINGS);
			} else if (self.targetedAs.contains(CTargetType.AIR) && !targetsAllowed.contains(CTargetType.AIR)) {
				receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_AIR_UNITS);
			} else if (self.targetedAs.contains(CTargetType.WARD) && !targetsAllowed.contains(CTargetType.WARD)) {
				receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_WARDS);
			} else if (targetsAllowed.contains(CTargetType.GROUND)) {
				receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_GROUND_UNIT);
			} else if (targetsAllowed.contains(CTargetType.STRUCTURE)) {
				receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_BUILDING);
			} else if (targetsAllowed.contains(CTargetType.AIR)) {
				receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_AN_AIR_UNIT);
			} else if (targetsAllowed.contains(CTargetType.WARD)) {
				receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_WARD);
			} else {
				receiver.targetCheckFailed(CommandStringErrorKeys.UNABLE_TO_TARGET_THIS_UNIT);
			}
		}
		return false;
	}

	/**
	 * Ultravision (the Night Elf ability and research effect) keeps the day sight radius at night.
	 */
	static boolean canBeAreaTargetedBy(final CUnit self, final CSimulation simulation, final CUnit source,
			final CAreaTargetVisibility visibility, final Set<CTargetType> targetsAllowed,
			final AbilityTargetCheckReceiver<CWidget> receiver) {
		switch (visibility) {
		case VISIBLE:
			return canBeTargetedBy(self, simulation, source, true, targetsAllowed, receiver);
		case NOT_HIDDEN_GHOST:
			if (isGhostInvisible(self) && isHiddenByInvisibility(self, simulation, source.getPlayerIndex())) {
				receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_UNIT_WITH_THIS_ACTION);
				return false;
			}
			return canBeTargetedBy(self, simulation, source, false, targetsAllowed, receiver);
		case NOT_INVISIBLE:
			if (isHiddenByInvisibility(self, simulation, source.getPlayerIndex())) {
				receiver.targetCheckFailed(CommandStringErrorKeys.MUST_TARGET_A_UNIT_WITH_THIS_ACTION);
				return false;
			}
			return canBeTargetedBy(self, simulation, source, false, targetsAllowed, receiver);
		default:
			return canBeTargetedBy(self, simulation, source, false, targetsAllowed, receiver);
		}
	}

	/**
	 * True while the unit is invisible through the Ghost ability, which a paused unit gives up.
	 */
	private static boolean isGhostInvisible(final CUnit self) {
		if (self.paused) {
			return false;
		}
		for (int i = 0, n = self.stateModBuffs.size(); i < n; i++) {
			final StateModBuff buff = self.stateModBuffs.get(i);
			if ((buff.getBuffType() == StateModBuffType.INVISIBLE) && (buff.getValue() != 0)
					&& ((buff.getValue() & StateModBuff.INVISIBLE_UNLESS_PAUSED) != 0)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * True when the unit's invisibility, not the fog, keeps the player from seeing it.
	 */
	static boolean isHiddenByInvisibility(final CUnit self, final CSimulation simulation, final int toPlayerIndex) {
		if ((self.visibility.invisLevels == 0) || self.isDead()
				|| ((self.visibility.detections & (1 << toPlayerIndex)) != 0)) {
			return false;
		}
		final CPlayer toPlayer = simulation.getPlayer(toPlayerIndex);
		final CPlayer owner = simulation.getPlayer(self.playerIndex);
		if ((toPlayerIndex == self.playerIndex) || owner.hasAlliance(toPlayerIndex, CAllianceType.SHARED_VISION)
				|| owner.hasAlliance(toPlayerIndex, CAllianceType.SHARED_VISION_FORCED)
				|| simulation.isUnitVisionShared(self, toPlayer)) {
			return false;
		}
		return !toPlayer.getFogOfWar().isDetecting(simulation, simulation.getPathingGrid(), self.getX(), self.getY(),
				self.visibility.invisLevels);
	}

	static float getCurrentSightRadius(final CUnit self, final CSimulation game) {
		if (game.isDay() || (self.visibility.ultravisionSources > 0)) {
			return self.unitType.getSightRadiusDay();
		}
		return self.unitType.getSightRadiusNight();
	}

	/**
	 * How far past its acquisition range a capped unit still sees; the sight cells are 128 wide, so any value from 4
	 * to 53 gives the same cells for every unit type.
	 */
	private static final float SIGHT_CAP_SLACK = 32;

	// A building with only a melee attack (the Night Elf Tree of Life) keeps its full sight; the cap is the one measured for
	// towers, which shoot.
	private static final int MELEE_ATTACK_RANGE = 128;

	static void initSightCap(final CUnit self, final CSimulation game) {
		final CUnitType type = self.unitType;
		self.visibility.sightCapped = (game.getPlayer(self.playerIndex).getController() != CMapControl.USER)
				&& (type.getDefaultAcquisitionRange() > 0) && (!type.isBuilding() || hasRangedAttack(type));
	}

	private static boolean hasRangedAttack(final CUnitType type) {
		for (final CUnitAttack attack : type.getAttacks()) {
			if (attack.getRange() > MELEE_ATTACK_RANGE) {
				return true;
			}
		}
		return false;
	}

	/**
	 * What the unit's own player sees: a capped unit sees no farther than it acquires targets (plus a little).
	 */
	private static float getOwnSightRadius(final CUnit self, final CSimulation game) {
		final float sightRadius = getCurrentSightRadius(self, game);
		if (self.visibility.sightCapped) {
			return Math.min(sightRadius, self.unitType.getDefaultAcquisitionRange() + SIGHT_CAP_SLACK);
		}
		return sightRadius;
	}

	static boolean seesLessThanSharedSight(final CUnit self, final CSimulation game) {
		return self.visibility.sightCapped && (getOwnSightRadius(self, game) < getCurrentSightRadius(self, game));
	}

	static void updateFogOfWar(final CUnit self, final CSimulation game) {
		updateFogOfWar(self, game, game.getPlayer(self.playerIndex).getFogOfWar(), false);
	}

	/**
	 * What a player the owner shares vision with sees of the unit: the full radius, even for a capped unit.
	 */
	static void updateFogOfWarShared(final CUnit self, final CSimulation game, final CPlayerFogOfWar fogOfWar) {
		updateFogOfWar(self, game, fogOfWar, true);
	}

	private static void updateFogOfWar(final CUnit self, final CSimulation game, final CPlayerFogOfWar fogOfWar,
			final boolean shared) {
		if (!self.isDead() && !self.hidden) {
			final float sightRadius = shared ? getCurrentSightRadius(self, game) : getOwnSightRadius(self, game);
			if (sightRadius > 0) {
				final boolean flying = self.getMovementType() == MovementType.FLY;
				final float myX = self.getX();
				final float myY = self.getY();
				final int myZ = flying ? Integer.MAX_VALUE : game.getTerrainHeight(myX, myY);
				final int sightCells = CPlayerFogOfWar.getSightCells(sightRadius);
				CUnitVisionStamp stamp = null;
				if (sightCells <= CUnitVisionStamp.MAX_SIGHT_CELLS) {
					final boolean ownStamp = !shared || !self.visibility.sightCapped;
					stamp = ownStamp ? self.visibility.visionStamp : self.visibility.sharedVisionStamp;
					if (stamp == null) {
						stamp = new CUnitVisionStamp();
						if (ownStamp) {
							self.visibility.visionStamp = stamp;
						}
						else {
							self.visibility.sharedVisionStamp = stamp;
						}
					}
				}
				scanSight(game, game.getPathingGrid(), fogOfWar, myX, myY, sightCells, flying, myZ,
						self.visibility.detectorLevels, stamp, game.getVisionBlockerVersion());
			}
		}
	}

	/**
	 * Shows the cells the viewer sees. With a stamp, what the terrain and the sight blockers decide is kept from one
	 * update to the next while the viewer's cell, sight, height and the blockers stay the same; without one, it is
	 * worked out again.
	 */
	static void scanSight(final CSightWorld game, final PathingGrid pathingGrid, final CPlayerFogOfWar fogOfWar,
			final float myX, final float myY, final int sightCells, final boolean flying, final int myZ,
			final List<Integer> detectorLevels, final CUnitVisionStamp stamp, final int blockerVersion) {
		byte detections = 0;
		for (int d = 0, dn = detectorLevels.size(); d < dn; d++) {
			final int detectionLevel = detectorLevels.get(d);
			if ((detectionLevel >> 8) > 0) {
				detections |= (byte) detectionLevel;
			}
		}
		final int myXi = pathingGrid.getFogOfWarIndexX(myX);
		final int myYi = pathingGrid.getFogOfWarIndexY(myY);
		fogOfWar.setDetecting(myXi, myYi, CFogState.VISIBLE, detections);

		// Terrain and sight blockers are read at the first pathing cell of each fog cell, not at the unit's offset
		// within its cell: the cell centre hides far more than 1.29 does, and the offset made it depend on the step.
		final float cellX = pathingGrid.getFogOfWarSampleX(myXi);
		final float cellY = pathingGrid.getFogOfWarSampleY(myYi);
		byte[] cardinalNotes = null;
		byte[] diagonalNotes = null;
		if (stamp != null) {
			stamp.match(myXi, myYi, sightCells, myZ, flying, blockerVersion);
			cardinalNotes = stamp.cardinalNotes();
			diagonalNotes = stamp.diagonalNotes();
		}
		fogOfWar.setViewerCell(myXi, myYi);
		for (int a = 1; a <= sightCells; a++) {
			detections = 0;
			for (int d = 0, dn = detectorLevels.size(); d < dn; d++) {
				final int detectionLevel = detectorLevels.get(d);
				if ((detectionLevel >> 8) > a) {
					detections |= (byte) detectionLevel;
				}
			}
			final int slot = a - 1;
			final int near = (a - 1) * CPlayerFogOfWar.GRID_STEP;
			final int far = a * CPlayerFogOfWar.GRID_STEP;
			if (stamp != null) {
				fogOfWar.checkCardinalVision(game, pathingGrid, detections, flying, myXi, myYi - a, myXi,
						(myYi - a) + 1, cellX, cellY - far, cellX, cellY - near, myZ, cardinalNotes, slot);
				fogOfWar.checkCardinalVision(game, pathingGrid, detections, flying, myXi, myYi + a, myXi,
						(myYi + a) - 1, cellX, cellY + far, cellX, cellY + near, myZ, cardinalNotes,
						sightCells + slot);
				fogOfWar.checkCardinalVision(game, pathingGrid, detections, flying, myXi - a, myYi, (myXi - a) + 1,
						myYi, cellX - far, cellY, cellX - near, cellY, myZ, cardinalNotes, (2 * sightCells) + slot);
				fogOfWar.checkCardinalVision(game, pathingGrid, detections, flying, myXi + a, myYi, (myXi + a) - 1,
						myYi, cellX + far, cellY, cellX + near, cellY, myZ, cardinalNotes, (3 * sightCells) + slot);
			}
			else {
				fogOfWar.checkCardinalVision(game, pathingGrid, detections, flying, myXi, myYi - a, myXi,
						(myYi - a) + 1, cellX, cellY - far, cellX, cellY - near, myZ);
				fogOfWar.checkCardinalVision(game, pathingGrid, detections, flying, myXi, myYi + a, myXi,
						(myYi + a) - 1, cellX, cellY + far, cellX, cellY + near, myZ);
				fogOfWar.checkCardinalVision(game, pathingGrid, detections, flying, myXi - a, myYi, (myXi - a) + 1,
						myYi, cellX - far, cellY, cellX - near, cellY, myZ);
				fogOfWar.checkCardinalVision(game, pathingGrid, detections, flying, myXi + a, myYi, (myXi + a) - 1,
						myYi, cellX + far, cellY, cellX + near, cellY, myZ);
			}
		}

		for (int y = 1; y <= sightCells; y++) {
			for (int x = 1; x <= sightCells; x++) {
				// Along a row the cells in sight come first, so the first one out ends the row.
				if (!CPlayerFogOfWar.isInSight(x, y, sightCells)) {
					break;
				}
				{
					final float distance = (x * x) + (y * y);
					detections = 0;
					for (int d = 0, dn = detectorLevels.size(); d < dn; d++) {
						final int detectionLevel = detectorLevels.get(d);
						if (((detectionLevel >> 8) * (detectionLevel >> 8)) > distance) {
							detections |= (byte) detectionLevel;
						}
					}
					final int xf = x * CPlayerFogOfWar.GRID_STEP;
					final int yf = y * CPlayerFogOfWar.GRID_STEP;
					final int slot = (((y - 1) * sightCells) + (x - 1)) * 4;

					if (stamp != null) {
						fogOfWar.checkDiagonalVision(game, pathingGrid, detections, flying, x, y, myXi - x, myYi - y,
								(myXi - x) + 1, (myYi - y) + 1, cellX - xf, cellY - yf,
								(cellX - xf) + CPlayerFogOfWar.GRID_STEP, (cellY - yf) + CPlayerFogOfWar.GRID_STEP,
								myZ, diagonalNotes, slot);
						fogOfWar.checkDiagonalVision(game, pathingGrid, detections, flying, x, y, myXi - x, myYi + y,
								(myXi - x) + 1, (myYi + y) - 1, cellX - xf, cellY + yf,
								(cellX - xf) + CPlayerFogOfWar.GRID_STEP, (cellY + yf) - CPlayerFogOfWar.GRID_STEP,
								myZ, diagonalNotes, slot + 1);
						fogOfWar.checkDiagonalVision(game, pathingGrid, detections, flying, x, y, myXi + x, myYi - y,
								(myXi + x) - 1, (myYi - y) + 1, cellX + xf, cellY - yf,
								(cellX + xf) - CPlayerFogOfWar.GRID_STEP, (cellY - yf) + CPlayerFogOfWar.GRID_STEP,
								myZ, diagonalNotes, slot + 2);
						fogOfWar.checkDiagonalVision(game, pathingGrid, detections, flying, x, y, myXi + x, myYi + y,
								(myXi + x) - 1, (myYi + y) - 1, cellX + xf, cellY + yf,
								(cellX + xf) - CPlayerFogOfWar.GRID_STEP, (cellY + yf) - CPlayerFogOfWar.GRID_STEP,
								myZ, diagonalNotes, slot + 3);
					}
					else {
						fogOfWar.checkDiagonalVision(game, pathingGrid, detections, flying, x, y, myXi - x, myYi - y,
								(myXi - x) + 1, (myYi - y) + 1, cellX - xf, cellY - yf,
								(cellX - xf) + CPlayerFogOfWar.GRID_STEP, (cellY - yf) + CPlayerFogOfWar.GRID_STEP,
								myZ);
						fogOfWar.checkDiagonalVision(game, pathingGrid, detections, flying, x, y, myXi - x, myYi + y,
								(myXi - x) + 1, (myYi + y) - 1, cellX - xf, cellY + yf,
								(cellX - xf) + CPlayerFogOfWar.GRID_STEP, (cellY + yf) - CPlayerFogOfWar.GRID_STEP,
								myZ);
						fogOfWar.checkDiagonalVision(game, pathingGrid, detections, flying, x, y, myXi + x, myYi - y,
								(myXi + x) - 1, (myYi - y) + 1, cellX + xf, cellY - yf,
								(cellX + xf) - CPlayerFogOfWar.GRID_STEP, (cellY - yf) + CPlayerFogOfWar.GRID_STEP,
								myZ);
						fogOfWar.checkDiagonalVision(game, pathingGrid, detections, flying, x, y, myXi + x, myYi + y,
								(myXi + x) - 1, (myYi + y) - 1, cellX + xf, cellY + yf,
								(cellX + xf) - CPlayerFogOfWar.GRID_STEP, (cellY + yf) - CPlayerFogOfWar.GRID_STEP,
								myZ);
					}
				}
			}
		}
		fogOfWar.clearViewerCell();
	}

	static void updateSeenBy(final CUnit self, final CSimulation simulation, final int playerCount) {
		// A dead unit counts as visible everywhere; dying unseen under the black mask does not make it seen (1.29).
		if (self.isDead()) {
			return;
		}
		for (int i = 0; i < playerCount; i++) {
			if (((self.visibility.seenByPlayers & (1L << i)) == 0) && isVisible(self, simulation, i)) {
				self.visibility.seenByPlayers |= 1L << i;
			}
		}
	}

	static boolean isVisible(final CUnit self, final CSimulation simulation, final int toPlayerIndex) {
		final CPlayer toPlayer = simulation.getPlayer(toPlayerIndex);
		final CPlayer owner = simulation.getPlayer(self.playerIndex);
		if (self.isDead() || (((toPlayerIndex == self.playerIndex)
				|| owner.hasAlliance(toPlayerIndex, CAllianceType.SHARED_VISION)
				|| owner.hasAlliance(toPlayerIndex, CAllianceType.SHARED_VISION_FORCED))
				&& (getCurrentSightRadius(self, simulation) > 0))) {
			return true;
		}
		// Takes effect at once, not at the next fog update (measured).
		if (simulation.isUnitVisionShared(self, toPlayer)) {
			return true;
		}
		if ((self.visibility.invisLevels > 0) && ((self.visibility.detections & (1 << toPlayerIndex)) == 0)) {
			return toPlayer.getFogOfWar().isDetecting(simulation, simulation.getPathingGrid(), self.getX(), self.getY(),
					self.visibility.invisLevels);
		}
		// Measured on 1.29: the neutral players see every unit, behind trees or out of any sight range alike, so
		// creeps acquire and attack without line of sight.
		if (simulation.isNeutralPlayer(toPlayerIndex)) {
			return true;
		}
		return toPlayer.getFogOfWar().isVisible(simulation, simulation.getPathingGrid(), self.getX(), self.getY());
	}

}
