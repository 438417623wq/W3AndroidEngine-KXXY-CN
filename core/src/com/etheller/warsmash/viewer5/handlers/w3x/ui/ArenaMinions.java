package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.IntMap;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.units.GameObject;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnitClassification;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityMove;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CAbilityHero;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.item.shop.CAbilitySellUnits;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTargetVisitor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.types.definitions.impl.AbilityFields;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.BehaviorTargetUnitVisitor;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehavior;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.behaviors.CBehaviorCategory;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.attacks.CUnitAttack;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.data.CAbilityData;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.COrder;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayerUnitOrderListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.CWidgetAbilityTargetCheckReceiver;

/**
 * The minions of the Hero Arena scheme: units of the player that a skill of the hero made (summons, illusions and
 * clones), units the player hired at a camp or a tavern, and units that a spell of its own units took (Charm,
 * Possession, Control Magic) or raised (Animate Dead), for as long as they stay its own. Every few steps of the game they think by
 * {@link ArenaMinionRules} and get what follows as ordinary orders of the player, given through the same listener a
 * click gives them through; the simulation itself does nothing of its own for them. The player may give one an order
 * by hand (dragging from its button, or selecting it); it keeps to that until the order is done and then thinks again.
 * Units the player trained or had from the start are no minions.
 */
final class ArenaMinions {
	/** A minion made by a skill of the hero: a summon. */
	static final int SUMMON = 0;
	/** An illusion or a clone of the hero. */
	static final int CLONE = 1;
	/** A unit the player hired. */
	static final int HIRED = 2;
	/** A unit a spell of the player's own units took (Charm, Possession, Control Magic) or raised (Animate Dead); a script's gift is none. */
	static final int TAKEN = 3;

	/** How long after the hero's own order a new unit near it still counts as made by it, in simulation steps. */
	static final int CAST_STEPS = 80;
	/** How near the hero a unit made by its cast appears, in map units. */
	static final float CAST_REACH = 1200f;
	/** How near a camp or a tavern a hired unit appears, in map units. */
	static final float SHOP_REACH = 900f;
	/** An order given by hand is waited for this long before it counts as done, in simulation steps. */
	static final int MANUAL_GRACE_STEPS = 10;
	/** An order given by hand is let go of after this long at the latest, in simulation steps. */
	static final int MANUAL_MAX_STEPS = 600;
	/** Allied soldiers this far inside a tower's range take its shots. */
	static final float COVER_MARGIN = 150f;
	/** A step long before the game began, so that differences to it never overflow. */
	private static final int NEVER = -1_000_000;
	private static final int MAX_TOWERS = 16;
	private static final int MAX_ORDERS = 48;
	private static final int MANUAL_NONE = 0;
	private static final int MANUAL_ATTACK = 1;
	private static final int MANUAL_MOVE = 2;
	private static final int MANUAL_OTHER = 3;
	private static final int SEEN_ALIVE = 0;
	private static final int SEEN_DEAD = 1;
	/** Alive again after being a corpse of the player's without being raised: Resurrection, which gives back its own. */
	private static final int SEEN_REVIVED = 2;

	/** One minion and what it keeps between thinks. */
	static final class Minion {
		CUnit unit;
		int kind;
		/** The hero's skill that made it, null when no skill did (hired, an item, a script). */
		War3ID skill;
		final ArenaMinionRules.State state = new ArenaMinionRules.State();
		int manual;
		int manualTarget;
		int manualSince;
		boolean seenThisThink;
	}

	/** The minions behind one button: those of one skill, or those of one unit type without a skill. */
	static final class Group {
		War3ID skill;
		War3ID type;
		final List<CUnit> units = new ArrayList<>();

		CUnit first() {
			return this.units.isEmpty() ? null : this.units.get(0);
		}
	}

	interface Host {
		CSimulation simulation();

		CPlayer localPlayer();

		CPlayerUnitOrderListener orders();

		/** Whether the player has the unit selected, which gives it to the player's own hand. */
		boolean selected(CUnit unit);

		/** Runs the action while the simulation makes no step. */
		void held(Runnable action);
	}

	private final Host host;
	private final IntMap<Minion> minions = new IntMap<>();
	private final List<Minion> pool = new ArrayList<>();
	private final List<Minion> order = new ArrayList<>();
	private final Map<War3ID, War3ID[]> skillUnits = new HashMap<>();
	private final ArenaMinionRules.Seen seen = new ArenaMinionRules.Seen();
	private final float[] towerX = new float[MAX_TOWERS];
	private final float[] towerY = new float[MAX_TOWERS];
	private final float[] towerRange = new float[MAX_TOWERS];
	private final int[] towerTarget = new int[MAX_TOWERS];
	private final boolean[] towerCovered = new boolean[MAX_TOWERS];
	private int towers;
	private final CUnit[] pendingUnit = new CUnit[MAX_ORDERS];
	private final int[] pendingAct = new int[MAX_ORDERS];
	private final int[] pendingTarget = new int[MAX_ORDERS];
	private int pending;
	private final List<Group> skillGroups = new ArrayList<>();
	private final List<Group> extraGroups = new ArrayList<>();
	private final List<Group> groupPool = new ArrayList<>();
	private final Runnable thinkHeld = this::thinkHeld;
	private CUnit hero;
	private int lock;
	private int lastThink = NEVER;
	/**
	 * The player's units seen at the last think: the step they were last seen at and what they were then (alive, a
	 * corpse, or revived without being raised). Handle ids are given again after a unit is gone, so only the unit itself
	 * tells a unit that appeared since.
	 */
	private final Map<CUnit, int[]> ownSeen = new IdentityHashMap<>();
	private boolean firstThink = true;
	private War3ID castSkill;
	private War3ID castType;
	private int castStep = NEVER;
	private boolean ownOrder;
	private int version;

	ArenaMinions(final Host host) {
		this.host = host;
	}

	/** The scheme was left or the hero changed for good: everything is forgotten and thought anew. */
	void reset() {
		for (final Minion minion : this.minions.values()) {
			this.pool.add(minion);
		}
		this.minions.clear();
		this.order.clear();
		clearGroups();
		this.lastThink = NEVER;
		this.ownSeen.clear();
		this.firstThink = true;
		this.castSkill = null;
		this.castType = null;
		this.castStep = NEVER;
		this.version++;
	}

	/** Changes whenever the buttons the minions give may change. */
	int version() {
		return this.version;
	}

	/** The groups of the skills: the hero's skill buttons with living minions behind them. */
	List<Group> skillGroups() {
		return this.skillGroups;
	}

	/** The minions no skill made (hired ones, an item's), one group a unit type, each with a button of its own. */
	List<Group> extraGroups() {
		return this.extraGroups;
	}

	/** The group of the skill, or null when the skill has no living minion. */
	Group groupOf(final War3ID skill) {
		if (skill == null) {
			return null;
		}
		for (int i = 0; i < this.skillGroups.size(); i++) {
			final Group group = this.skillGroups.get(i);
			if (skill.equals(group.skill) && !group.units.isEmpty()) {
				return group;
			}
		}
		return null;
	}

	/** The group of minions of the unit type that no skill made, or null when none of them lives. */
	Group extraGroupOf(final War3ID type) {
		if (type == null) {
			return null;
		}
		for (int i = 0; i < this.extraGroups.size(); i++) {
			final Group group = this.extraGroups.get(i);
			if (type.equals(group.type) && !group.units.isEmpty()) {
				return group;
			}
		}
		return null;
	}

	/** The minion of the unit, null for a unit that is none. */
	Minion minion(final CUnit unit) {
		final Minion minion = unit == null ? null : this.minions.get(unit.getHandleId());
		return (minion != null) && (minion.unit == unit) ? minion : null;
	}

	/**
	 * An order went out for a unit of the player. The hero's own order tells which skill or item a unit appearing next
	 * came of; an order the player gave a minion by hand keeps it from thinking until the order is done.
	 */
	void ordered(final int unitHandleId, final int abilityHandleId, final int orderId) {
		if (this.ownOrder) {
			return;
		}
		final CSimulation game = this.host.simulation();
		if ((this.hero != null) && (this.hero.getHandleId() == unitHandleId)) {
			// Only a spell or an item makes units; a walk or an attack given meanwhile must not take the credit.
			final War3ID skill = heroSkillOf(this.hero, abilityHandleId);
			if ((skill != null) || isItemUse(orderId)) {
				this.castSkill = skill;
				this.castType = null;
				this.castStep = game.getGameTurnTick();
			}
			return;
		}
		final Minion minion = this.minions.get(unitHandleId);
		if (minion != null) {
			minion.manual = MANUAL_OTHER;
			minion.manualTarget = 0;
			minion.manualSince = game.getGameTurnTick();
		}
	}

	private static boolean isItemUse(final int orderId) {
		return ((orderId >= OrderIds.itemUseFirst(false)) && (orderId <= OrderIds.itemUseLast(false)))
				|| ((orderId >= OrderIds.itemUseFirst(true)) && (orderId <= OrderIds.itemUseLast(true)));
	}

	/** The skill of the hero the ability is, null for anything else (an item, the hero's learning, a command). */
	private static War3ID heroSkillOf(final CUnit hero, final int abilityHandleId) {
		final CAbilityHero heroData = hero.getHeroData();
		if (heroData == null) {
			return null;
		}
		for (final CAbility ability : hero.getAbilities()) {
			if (ability.getHandleId() == abilityHandleId) {
				final War3ID alias = ability.getAlias();
				return heroData.getCurrentSkills(hero).contains(alias) ? alias : null;
			}
		}
		return null;
	}

	/**
	 * Called on every frame: every few steps of the game the minions think, and the orders that follow go out.
	 *
	 * @param lockTarget the hero's locked target, 0 for none
	 */
	void update(final CUnit hero, final int lockTarget) {
		final CSimulation game = this.host.simulation();
		final int step = game.getGameTurnTick();
		if ((step >= this.lastThink) && ((step - this.lastThink) < ArenaMinionRules.THINK_STEPS)) {
			return;
		}
		this.lastThink = step;
		this.hero = hero;
		this.lock = lockTarget;
		this.pending = 0;
		this.host.held(this.thinkHeld);
		if (this.pending == 0) {
			return;
		}
		final CPlayerUnitOrderListener orders = this.host.orders();
		if (orders == null) {
			return;
		}
		this.ownOrder = true;
		try {
			for (int i = 0; i < this.pending; i++) {
				give(orders, this.pendingUnit[i], this.pendingAct[i], this.pendingTarget[i], 0, 0, false);
				this.pendingUnit[i] = null;
			}
		}
		finally {
			this.ownOrder = false;
		}
	}

	/** Reads the simulation; runs while it makes no step. */
	private void thinkHeld() {
		final CSimulation game = this.host.simulation();
		final int step = game.getGameTurnTick();
		final CPlayer player = this.host.localPlayer();
		final CUnit hero = this.hero;
		final boolean heroAlive = (hero != null) && !hero.isDead() && !hero.isHidden();
		for (int i = 0; i < this.order.size(); i++) {
			this.order.get(i).seenThisThink = false;
		}
		this.towers = 0;
		int attacker = 0;
		float attackerDistance = Float.MAX_VALUE;
		int ownCount = 0;
		final List<CUnit> units = game.getUnits();
		for (int i = 0; i < units.size(); i++) {
			final CUnit unit = units.get(i);
			final int handle = unit.getHandleId();
			if (unit.isDead()) {
				if (unit.getPlayerIndex() == player.getId()) {
					// A corpse of the player's is kept in sight, so that a unit coming back from it is not taken for a
					// new one.
					int[] seenAt = this.ownSeen.get(unit);
					if (seenAt == null) {
						seenAt = new int[2];
						this.ownSeen.put(unit, seenAt);
					}
					seenAt[0] = step;
					seenAt[1] = SEEN_DEAD;
					ownCount++;
				}
				continue;
			}
			if (unit.getPlayerIndex() == player.getId()) {
				int[] seenAt = this.ownSeen.get(unit);
				final boolean isNew = seenAt == null;
				final boolean wasDead = !isNew && (seenAt[1] == SEEN_DEAD);
				if (isNew) {
					seenAt = new int[2];
					this.ownSeen.put(unit, seenAt);
				}
				else if (wasDead && !unit.isAnimatedCorpse()) {
					seenAt[1] = SEEN_REVIVED;
				}
				else if (wasDead) {
					seenAt[1] = SEEN_ALIVE;
				}
				seenAt[0] = step;
				ownCount++;
				final boolean taken = !this.firstThink && ArenaMinionRules.takenOver(isNew,
						unit.getSpellOwnerChangeStep() < 0 ? -1 : step - unit.getSpellOwnerChangeStep(), wasDead && unit.isAnimatedCorpse(), seenAt[1] == SEEN_REVIVED);
				Minion minion = this.minions.get(handle);
				if ((minion != null) && (minion.unit != unit)) {
					drop(this.order.indexOf(minion));
					minion = null;
				}
				if ((minion == null) && heroAlive && (unit != hero) && (seenAt[1] != SEEN_REVIVED)) {
					minion = classify(game, player, hero, unit, !this.firstThink && isNew, taken, step);
				}
				if (minion != null) {
					minion.seenThisThink = true;
				}
				continue;
			}
			if (!heroAlive || unit.isUnitAlly(player)) {
				continue;
			}
			final float heroDistance = (float) hero.distance(unit.getX(), unit.getY());
			if (unit.isBuilding()) {
				final float range = attackRange(unit);
				if ((range > 0) && (this.towers < MAX_TOWERS)
						&& (heroDistance <= (range + ArenaMinionRules.radius(attackRange(hero)) + 1500))) {
					this.towerX[this.towers] = unit.getX();
					this.towerY[this.towers] = unit.getY();
					this.towerRange[this.towers] = range;
					this.towerTarget[this.towers] = targetOf(unit);
					this.towerCovered[this.towers] = false;
					this.towers++;
				}
			}
			if ((targetOf(unit) == hero.getHandleId()) && (heroDistance < attackerDistance)) {
				attacker = handle;
				attackerDistance = heroDistance;
			}
		}
		if (this.ownSeen.size() > ownCount) {
			for (final Iterator<int[]> seen = this.ownSeen.values().iterator(); seen.hasNext();) {
				if (seen.next()[0] != step) {
					seen.remove();
				}
			}
		}
		// Units the player has when the hero is first there are not new, whenever the map made them.
		this.firstThink &= !heroAlive;
		dropGone();
		if (this.towers > 0) {
			findCover(units, player);
		}
		if (heroAlive) {
			final float radius = ArenaMinionRules.radius(attackRange(hero));
			final float back = ArenaMinionRules.back(game.getGameplayConstants().getFollowRange(), radius);
			final CUnit lockUnit = this.lock == 0 ? null : game.getUnit(this.lock);
			final CUnit attackerUnit = attacker == 0 ? null : game.getUnit(attacker);
			for (int i = 0; i < this.order.size(); i++) {
				think(game, player, this.order.get(i), hero, radius, back, lockUnit, attackerUnit, step);
			}
		}
		else {
			for (int i = 0; i < this.order.size(); i++) {
				this.order.get(i).state.clear();
			}
		}
		rebuildGroups();
	}

	private void think(final CSimulation game, final CPlayer player, final Minion minion, final CUnit hero,
			final float radius, final float back, final CUnit lockUnit, final CUnit attackerUnit, final int step) {
		final CUnit unit = minion.unit;
		if (minion.manual != MANUAL_NONE) {
			if (!manualDone(game, minion, step)) {
				return;
			}
			TouchInputRouter.debug("arena minion " + unit.getHandleId() + ": hand order done");
			minion.manual = MANUAL_NONE;
		}
		if (this.host.selected(unit) || unit.isHidden() || isCasting(unit)) {
			return;
		}
		final ArenaMinionRules.Seen seen = this.seen;
		seen.clear();
		seen.hero = true;
		seen.heroDistance = (float) unit.distance(hero.getX(), hero.getY());
		seen.radius = radius;
		seen.back = back;
		if ((lockUnit != null) && canAttack(game, player, unit, lockUnit)) {
			seen.lock = lockUnit.getHandleId();
			seen.lockDistance = (float) hero.distance(lockUnit.getX(), lockUnit.getY());
			seen.lockUncovered = uncovered(lockUnit);
		}
		if ((attackerUnit != null) && canAttack(game, player, unit, attackerUnit)) {
			seen.attacker = attackerUnit.getHandleId();
			seen.attackerDistance = (float) hero.distance(attackerUnit.getX(), attackerUnit.getY());
			seen.attackerUncovered = uncovered(attackerUnit);
		}
		for (int t = 0; t < this.towers; t++) {
			if (this.towerTarget[t] == unit.getHandleId()) {
				seen.towerOnMinion = true;
			}
		}
		final ArenaMinionRules.Act act = ArenaMinionRules.decide(seen, minion.state, step);
		switch (act) {
		case FOLLOW:
			if (!runs(game, unit, OrderIds.move, hero.getHandleId())
					&& (unit.getFirstAbilityOfType(CAbilityMove.class) != null)) {
				queue(unit, OrderIds.move, hero.getHandleId());
			}
			break;
		case ATTACK:
			if (!runs(game, unit, OrderIds.attack, seen.chosen) && (targetOf(unit) != seen.chosen)) {
				queue(unit, OrderIds.attack, seen.chosen);
			}
			break;
		default:
			break;
		}
	}

	private void queue(final CUnit unit, final int orderId, final int target) {
		if (this.pending >= MAX_ORDERS) {
			return;
		}
		this.pendingUnit[this.pending] = unit;
		this.pendingAct[this.pending] = orderId;
		this.pendingTarget[this.pending] = target;
		this.pending++;
	}

	/**
	 * Gives one minion an order as a click would: an attack on a unit, a walk after a unit, or a walk to a point.
	 *
	 * @return whether it went out
	 */
	private boolean give(final CPlayerUnitOrderListener orders, final CUnit unit, final int orderId,
			final int target, final float x, final float y, final boolean point) {
		if ((unit == null) || unit.isDead()) {
			return false;
		}
		if (orderId == OrderIds.attack) {
			final CAbilityAttack attack = unit.getFirstAbilityOfType(CAbilityAttack.class);
			if (attack == null) {
				return false;
			}
			TouchInputRouter.debug("arena minion " + unit.getHandleId() + ": attack " + target);
			orders.issueTargetOrder(unit.getHandleId(), attack.getHandleId(), OrderIds.attack, target, false);
			return true;
		}
		final CAbilityMove move = unit.getFirstAbilityOfType(CAbilityMove.class);
		if (move == null) {
			return false;
		}
		if (point) {
			TouchInputRouter.debug("arena minion " + unit.getHandleId() + ": move to " + Math.round(x) + ","
					+ Math.round(y));
			orders.issuePointOrder(unit.getHandleId(), move.getHandleId(), OrderIds.move, x, y, false);
		}
		else {
			TouchInputRouter.debug("arena minion " + unit.getHandleId() + ": follow " + target);
			orders.issueTargetOrder(unit.getHandleId(), move.getHandleId(), OrderIds.move, target, false);
		}
		return true;
	}

	/**
	 * The player dragged from a minion button: every minion of the group attacks the enemy, or walks to the point when
	 * no enemy was under the finger. They keep to that until it is done and then think again.
	 */
	void command(final Group group, final CUnit enemy, final float x, final float y) {
		final CPlayerUnitOrderListener orders = this.host.orders();
		if ((group == null) || (orders == null)) {
			return;
		}
		final int step = this.host.simulation().getGameTurnTick();
		this.ownOrder = true;
		try {
			for (int i = 0; i < group.units.size(); i++) {
				final CUnit unit = group.units.get(i);
				final Minion minion = minion(unit);
				final boolean attack = (enemy != null) && (unit.getFirstAbilityOfType(CAbilityAttack.class) != null);
				final boolean given = attack ? give(orders, unit, OrderIds.attack, enemy.getHandleId(), 0, 0, false)
						: give(orders, unit, OrderIds.move, 0, x, y, true);
				if (given && (minion != null)) {
					minion.manual = attack ? MANUAL_ATTACK : MANUAL_MOVE;
					minion.manualTarget = attack ? enemy.getHandleId() : 0;
					minion.manualSince = step;
					minion.state.clear();
				}
			}
		}
		finally {
			this.ownOrder = false;
		}
	}

	/** Whether the order given by hand is done: the target is gone, the walk ended, or the unit idles. */
	private static boolean manualDone(final CSimulation game, final Minion minion, final int step) {
		final int age = step - minion.manualSince;
		if (age < MANUAL_GRACE_STEPS) {
			return false;
		}
		if (age >= MANUAL_MAX_STEPS) {
			return true;
		}
		final CUnit unit = minion.unit;
		final CBehavior behavior = unit.getCurrentBehavior();
		if ((behavior == null) || (behavior == unit.getStopBehavior())) {
			return true;
		}
		switch (minion.manual) {
		case MANUAL_ATTACK: {
			final CUnit target = game.getUnit(minion.manualTarget);
			return (target == null) || target.isDead() || (targetOf(unit) != minion.manualTarget);
		}
		case MANUAL_MOVE:
			return behavior.getBehaviorCategory() != CBehaviorCategory.MOVEMENT;
		default:
			return false;
		}
	}

	/** Makes a minion of a unit of the player seen for the first time, or returns null for a unit that is none. */
	private Minion classify(final CSimulation game, final CPlayer player, final CUnit hero, final CUnit unit,
			final boolean isNew, final boolean taken, final int step) {
		if (unit.isBuilding() || (unit.getFirstAbilityOfType(CAbilityMove.class) == null)
				|| (attackRange(unit) <= 0)) {
			return null;
		}
		final boolean sameHero = unit.isHero() && unit.getTypeId().equals(hero.getTypeId());
		// A cast takes the credit for one unit type only, so that units a script makes about the same time are not
		// taken for its summons.
		final boolean recentCast = isNew && ((step - this.castStep) <= CAST_STEPS)
				&& (hero.distance(unit.getX(), unit.getY()) <= CAST_REACH)
				&& ((this.castType == null) || this.castType.equals(unit.getTypeId()));
		final War3ID cast = recentCast ? this.castSkill : null;
		int kind;
		War3ID skill = null;
		if (unit.isIllusion() || sameHero) {
			kind = CLONE;
			skill = cast != null ? cast : mirrorSkill(game, hero);
			if (recentCast) {
				this.castType = unit.getTypeId();
			}
		}
		else if (taken && !unit.isHero()) {
			kind = TAKEN;
		}
		else if ((skill = dataSkill(game, hero, unit.getTypeId())) != null) {
			kind = SUMMON;
			if (recentCast && skill.equals(this.castSkill)) {
				this.castType = unit.getTypeId();
			}
		}
		else if (unit.isHero()) {
			if (isNew) {
				TouchInputRouter.debug("arena minion " + unit.getHandleId() + " " + unit.getUnitType().getName()
						+ ": none, a hero");
			}
			return null;
		}
		else if (recentCast || unit.getClassifications().contains(CUnitClassification.SUMMONED)) {
			kind = SUMMON;
			skill = cast;
			if (recentCast) {
				this.castType = unit.getTypeId();
			}
		}
		else if (isNew && hiredNear(game, player, unit)) {
			kind = HIRED;
		}
		else {
			if (isNew) {
				TouchInputRouter.debug("arena minion " + unit.getHandleId() + " " + unit.getUnitType().getName()
						+ ": none, cast " + this.castSkill + " " + (step - this.castStep) + " steps ago");
			}
			return null;
		}
		final Minion minion = this.pool.isEmpty() ? new Minion() : this.pool.remove(this.pool.size() - 1);
		minion.unit = unit;
		minion.kind = kind;
		minion.skill = skill;
		minion.state.clear();
		minion.manual = MANUAL_NONE;
		minion.manualTarget = 0;
		minion.manualSince = 0;
		this.minions.put(unit.getHandleId(), minion);
		this.order.add(minion);
		this.version++;
		TouchInputRouter.debug("arena minion " + unit.getHandleId() + " " + unit.getUnitType().getName() + ": kind "
				+ kind + (skill == null ? "" : " skill " + skill));
		return minion;
	}

	/** Drops the minions that died or are no longer the player's. */
	private void dropGone() {
		for (int i = this.order.size() - 1; i >= 0; i--) {
			final Minion minion = this.order.get(i);
			final CUnit unit = minion.unit;
			if (minion.seenThisThink && !unit.isDead()) {
				continue;
			}
			drop(i);
		}
	}

	private void drop(final int index) {
		final Minion minion = this.order.remove(index);
		if (this.minions.get(minion.unit.getHandleId()) == minion) {
			this.minions.remove(minion.unit.getHandleId());
		}
		minion.unit = null;
		this.pool.add(minion);
		this.version++;
	}

	/** Marks the towers under which allied soldiers stand, which take the shots instead of a minion. */
	private void findCover(final List<CUnit> units, final CPlayer player) {
		for (int i = 0; i < units.size(); i++) {
			final CUnit unit = units.get(i);
			if (unit.isDead() || unit.isHidden() || unit.isHero() || unit.isBuilding() || !unit.isUnitAlly(player)
					|| (minion(unit) != null) || (unit == this.hero)) {
				continue;
			}
			for (int t = 0; t < this.towers; t++) {
				if (!this.towerCovered[t] && (unit.distance(this.towerX[t], this.towerY[t]) <= (this.towerRange[t]
						+ COVER_MARGIN))) {
					this.towerCovered[t] = true;
				}
			}
		}
	}

	/** Whether the unit stands in reach of an enemy tower that no allied soldier stands under. */
	private boolean uncovered(final CUnit target) {
		for (int t = 0; t < this.towers; t++) {
			if (!this.towerCovered[t]
					&& (target.distance(this.towerX[t], this.towerY[t]) <= (this.towerRange[t] + COVER_MARGIN))) {
				return true;
			}
		}
		return false;
	}

	private void clearGroups() {
		for (final Group group : this.skillGroups) {
			group.units.clear();
			this.groupPool.add(group);
		}
		for (final Group group : this.extraGroups) {
			group.units.clear();
			this.groupPool.add(group);
		}
		this.skillGroups.clear();
		this.extraGroups.clear();
	}

	private void rebuildGroups() {
		clearGroups();
		for (int i = 0; i < this.order.size(); i++) {
			final Minion minion = this.order.get(i);
			final boolean bySkill = minion.skill != null;
			final List<Group> groups = bySkill ? this.skillGroups : this.extraGroups;
			Group group = null;
			for (int g = 0; g < groups.size(); g++) {
				final Group candidate = groups.get(g);
				if (bySkill ? minion.skill.equals(candidate.skill) : minion.unit.getTypeId().equals(candidate.type)) {
					group = candidate;
					break;
				}
			}
			if (group == null) {
				group = this.groupPool.isEmpty() ? new Group() : this.groupPool.remove(this.groupPool.size() - 1);
				group.skill = minion.skill;
				group.type = minion.unit.getTypeId();
				groups.add(group);
			}
			group.units.add(minion.unit);
		}
	}

	/** A skill of the hero whose data name the unit's type as the unit it summons (Summon Bear, Feral Spirit...). */
	private War3ID dataSkill(final CSimulation game, final CUnit hero, final War3ID type) {
		final CAbilityHero heroData = hero.getHeroData();
		if (heroData == null) {
			return null;
		}
		for (final War3ID skill : heroData.getCurrentSkills(hero)) {
			for (final War3ID summoned : summonedTypes(game, skill)) {
				if (summoned.equals(type)) {
					return skill;
				}
			}
		}
		return null;
	}

	private War3ID[] summonedTypes(final CSimulation game, final War3ID skill) {
		War3ID[] types = this.skillUnits.get(skill);
		if (types != null) {
			return types;
		}
		final CAbilityData abilityData = game.getAbilityData();
		final GameObject data = abilityData.getEditorData(skill.asStringValue());
		final List<War3ID> found = new ArrayList<>();
		if (data != null) {
			final int levels = Math.max(1, abilityData.getLevelCount(skill));
			for (int level = 1; level <= levels; level++) {
				for (final String value : data.getFieldAsList(AbilityFields.UNIT_ID + level)) {
					if ((value != null) && (value.trim().length() == 4)) {
						final War3ID id = War3ID.fromString(value.trim());
						if (!found.contains(id)) {
							found.add(id);
						}
					}
				}
			}
		}
		types = found.toArray(new War3ID[0]);
		this.skillUnits.put(skill, types);
		return types;
	}

	/** The hero's Mirror Image kind of skill, which an illusion seen without a cast most likely came of. */
	private static War3ID mirrorSkill(final CSimulation game, final CUnit hero) {
		final CAbilityHero heroData = hero.getHeroData();
		if (heroData == null) {
			return null;
		}
		for (final War3ID skill : heroData.getCurrentSkills(hero)) {
			final GameObject data = game.getAbilityData().getEditorData(skill.asStringValue());
			if ((data != null) && "AOmi".equals(data.readSLKTag("code")) && (hero.getAbilityLevel(skill) > 0)) {
				return skill;
			}
		}
		return null;
	}

	/** Whether a camp or a tavern of another player, which sells the unit's type, stands right by the new unit. */
	private static boolean hiredNear(final CSimulation game, final CPlayer player, final CUnit unit) {
		final List<CUnit> units = game.getUnits();
		for (int i = 0; i < units.size(); i++) {
			final CUnit shop = units.get(i);
			if (shop.isDead() || (shop.getPlayerIndex() == player.getId())
					|| (shop.distance(unit.getX(), unit.getY()) > SHOP_REACH)) {
				continue;
			}
			final CAbilitySellUnits sells = shop.getFirstAbilityOfType(CAbilitySellUnits.class);
			if ((sells != null) && sells.getUnitsSold().contains(unit.getTypeId())) {
				return true;
			}
		}
		return false;
	}

	private static boolean canAttack(final CSimulation game, final CPlayer player, final CUnit unit,
			final CUnit target) {
		if (target.isDead() || target.isHidden() || target.isInvulnerable() || target.isUnitAlly(player)
				|| !target.isVisible(game, player.getId())) {
			return false;
		}
		final CAbilityAttack attack = unit.getFirstAbilityOfType(CAbilityAttack.class);
		if (attack == null) {
			return false;
		}
		CWidgetAbilityTargetCheckReceiver.INSTANCE.reset();
		attack.checkCanTarget(game, unit, player.getId(), OrderIds.attack, false, target,
				CWidgetAbilityTargetCheckReceiver.INSTANCE);
		return CWidgetAbilityTargetCheckReceiver.INSTANCE.getTarget() != null;
	}

	/** The handle of the unit the unit attacks or walks after now, 0 for none. */
	private static int targetOf(final CUnit unit) {
		final CBehavior behavior = unit.getCurrentBehavior();
		if ((behavior == null) || (behavior.getBehaviorCategory() != CBehaviorCategory.ATTACK)) {
			return 0;
		}
		final CUnit target = behavior.visit(BehaviorTargetUnitVisitor.INSTANCE);
		return target == null ? 0 : target.getHandleId();
	}

	/**
	 * Whether the unit still carries out this order on this unit, walking there included, so it is not given again:
	 * an order given anew would start the walk or the swing over.
	 */
	private static boolean runs(final CSimulation game, final CUnit unit, final int orderId, final int target) {
		final COrder order = unit.getCurrentOrder();
		final CBehavior behavior = unit.getCurrentBehavior();
		if ((order == null) || (order.getOrderId() != orderId) || (behavior == null)
				|| (behavior == unit.getStopBehavior())) {
			return false;
		}
		final AbilityTarget at = order.getTarget(game);
		final CUnit targetUnit = at == null ? null : at.visit(AbilityTargetVisitor.UNIT);
		return (targetUnit != null) && (targetUnit.getHandleId() == target);
	}

	/** Whether the unit casts a spell now, which an order of the rules must not cut. */
	private static boolean isCasting(final CUnit unit) {
		final CBehavior behavior = unit.getCurrentBehavior();
		return (behavior != null) && (behavior.getBehaviorCategory() == CBehaviorCategory.SPELL)
				&& !behavior.isInBackswing();
	}

	static float attackRange(final CUnit unit) {
		if (unit.getFirstAbilityOfType(CAbilityAttack.class) == null) {
			return 0;
		}
		final List<CUnitAttack> attacks = unit.getCurrentAttacks();
		return (attacks == null) || attacks.isEmpty() ? 0 : attacks.get(0).getRange();
	}
}
