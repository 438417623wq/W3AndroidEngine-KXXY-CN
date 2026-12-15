package com.etheller.warsmash.viewer5.handlers.w3x.simulation;

/** Recall uses the recorded command stream and is accepted only in single player games. */
public final class CRpgRecall {
	public static final String PREFIX = "__rpg_recall__ ";
	private CRpgRecall() { }

	public static boolean eligible(final CUnit unit, final int player) {
		return unit != null && unit.getPlayerIndex() == player && unit.isHero() && !unit.isDead()
				&& !unit.isHidden() && !unit.isPaused() && !unit.isStunnedBySpell() && !unit.removedFromGame
				&& (unit.getCurrentBehavior() == null || unit.getCurrentBehavior().interruptable());
	}

	/** Own town hall nearest the starting location, then the player's starting location. */
	public static float[] automaticPoint(final CSimulation game, final int player) {
		final float[] start = game.getPlayer(player).getStartLocation();
		if (start == null || start.length < 2) return null;
		CUnit base = null;
		double nearest = Double.POSITIVE_INFINITY;
		for (final CUnit unit : game.getUnits()) {
			if (unit.getPlayerIndex() != player || unit.isDead() || unit.isHidden() || unit.removedFromGame
					|| !unit.getClassifications().contains(CUnitClassification.TOWNHALL)) continue;
			final double distance = StrictMath.pow(unit.getX() - start[0], 2) + StrictMath.pow(unit.getY() - start[1], 2);
			if (distance < nearest) { nearest = distance; base = unit; }
		}
		return base == null ? new float[] { start[0], start[1] } : new float[] { base.getX(), base.getY() };
	}

	public static String command(final CUnit hero, final float[] point) {
		return PREFIX + hero.getHandleId() + " " + point[0] + " " + point[1];
	}

	public static boolean accept(final CSimulation game, final int player, final String text) {
		if (text == null || !text.startsWith(PREFIX)) return false;
		if (!CReleaseCheats.isSinglePlayer(game, player)) return true;
		try {
			final String[] parts = text.substring(PREFIX.length()).trim().split("\\s+");
			if (parts.length != 3) return true;
			final CUnit hero = game.getUnit(Integer.parseInt(parts[0]));
			final float x = Float.parseFloat(parts[1]), y = Float.parseFloat(parts[2]);
			if (!eligible(hero, player) || !Float.isFinite(x) || !Float.isFinite(y)
					|| !game.getPathingGrid().contains(x, y)) return true;
			final float[] free = CUnitPlacement.findFreePoint(hero, x, y, game);
			if (!game.getPathingGrid().contains(free[0], free[1])
					|| !CUnitPlacement.fitsAt(hero, free[0], free[1], game.getWorldCollision(),
							game.getPathingGrid(), hero.getUnitType().getCollisionSize(), hero.getMovementType())) return true;
			hero.order(game, null, false);
			// The free-cell search already validated collision and terrain. A second unstuck search uses
			// different cell rounding and can move a valid landing back onto the blocked footprint.
			CUnitPlacement.setPoint(hero, free[0], free[1], game.getWorldCollision(), game.getRegionManager());
			game.unitRepositioned(hero);
		}
		catch (final NumberFormatException ignored) { }
		return true;
	}
}
