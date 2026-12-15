package com.etheller.warsmash.input.touch;

/**
 * Context-aware left/right mouse decision engine for the {@link ControlScheme#AUTO_LR} touch scheme.
 * <p>
 * Given the current command/cursor state, the capabilities of the selected units, and what lies under the finger,
 * decides whether a single tap should synthesize a left click (select / UI / confirm target / open shop) or a right
 * click (pure move / attack / gather / rally / pick up / repair / board / heal).
 */
public final class AutoMouseResolver {
	/** Selection contains an owned unit that can move. */
	public static final int CAP_MOVABLE = 1;
	/** Selection contains an owned unit or static structure (e.g. guard tower) that can attack. */
	public static final int CAP_ATTACKER = 2;
	/** Selection contains an owned worker (peon) that harvests, builds or repairs. */
	public static final int CAP_WORKER = 4;
	/** Selection contains an owned production structure with a rally point ability. */
	public static final int CAP_RALLYABLE = 8;
	/** Selection contains an owned unit with an inventory that can pick up items. */
	public static final int CAP_INVENTORY = 16;

	public enum TargetKind {
		/** Clickable UI, command card, menus, console frame (excluding the minimap). */
		INTERFACE,
		/** The minimap area: short tap jumps camera (LMB), hold issues map-wide right-click order (RMB). */
		MINIMAP,
		/** Open walkable ground. */
		GROUND,
		/** Own unit or building that the current selection has no smart interaction for: tap selects it. */
		OWN_UNIT,
		/** Own, allied or neutral unit/building that the selection can smart-act on (repair, return gold, board, heal, way gate). */
		SMART_INTERACT,
		/** Non-hostile shop, tavern or mercenary camp: left click opens it to buy items/units. */
		SHOP,
		/** Hostile unit, enemy building or hostile creep. */
		ENEMY,
		/** Harvestable tree or gold mine. */
		RESOURCE,
		/** Item lying on the ground. */
		ITEM,
		/** Non-tree destructable that can be attacked (barrels, gates, crates, rocks). */
		ATTACKABLE_DESTRUCTABLE,
		/** Any other non-hostile unit/object without smart interaction (allies, neutral passive). */
		OTHER;

		public static TargetKind fromPointKind(final PointKind kind, final boolean ownOrderTarget) {
			if (kind == null) {
				return INTERFACE;
			}
			switch (kind) {
			case GROUND:
				return GROUND;
			case OWN_UNIT:
				return OWN_UNIT;
			case ENEMY:
				return ENEMY;
			case RESOURCE:
				return RESOURCE;
			case ITEM:
				return ITEM;
			case OTHER:
				return ownOrderTarget ? SMART_INTERACT : OTHER;
			case INTERFACE:
			default:
				return INTERFACE;
			}
		}
	}

	public enum MouseAction {
		LEFT_CLICK,
		RIGHT_CLICK
	}

	private AutoMouseResolver() {
	}

	/**
	 * Resolves whether a single tap should be a left click or right click.
	 * <p>
	 * Priority order:
	 * <ol>
	 * <li>P0: Active command targeting, building placement ghost, or carried item always forces {@link MouseAction#LEFT_CLICK}.</li>
	 * <li>P3: Target semantics combined with selection capabilities determine LMB vs RMB.</li>
	 * </ol>
	 */
	public static MouseAction resolve(final boolean hasActiveCommand, final boolean isPlacingBuilding,
			final boolean isCarryingItem, final TargetKind kind, final int capabilities) {
		if (hasActiveCommand || isPlacingBuilding || isCarryingItem || (kind == null)) {
			return MouseAction.LEFT_CLICK;
		}
		switch (kind) {
		case INTERFACE:
		case MINIMAP:
		case OWN_UNIT:
		case SHOP:
		case OTHER:
			return MouseAction.LEFT_CLICK;
		case SMART_INTERACT:
			return MouseAction.RIGHT_CLICK;
		case GROUND:
			return (capabilities & (CAP_MOVABLE | CAP_RALLYABLE)) != 0
					? MouseAction.RIGHT_CLICK
					: MouseAction.LEFT_CLICK;
		case ENEMY:
			return (capabilities & (CAP_ATTACKER | CAP_MOVABLE)) != 0
					? MouseAction.RIGHT_CLICK
					: MouseAction.LEFT_CLICK;
		case RESOURCE:
			return (capabilities & (CAP_WORKER | CAP_RALLYABLE)) != 0
					? MouseAction.RIGHT_CLICK
					: MouseAction.LEFT_CLICK;
		case ITEM:
			return (capabilities & CAP_INVENTORY) != 0
					? MouseAction.RIGHT_CLICK
					: MouseAction.LEFT_CLICK;
		case ATTACKABLE_DESTRUCTABLE:
			return (capabilities & (CAP_ATTACKER | CAP_MOVABLE)) != 0
					? MouseAction.RIGHT_CLICK
					: MouseAction.LEFT_CLICK;
		default:
			return MouseAction.LEFT_CLICK;
		}
	}
}
