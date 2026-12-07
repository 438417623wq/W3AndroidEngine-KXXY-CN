package com.etheller.warsmash.parsers.jass.ai;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.IntFunction;

import com.badlogic.gdx.files.FileHandle;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.replay.GameReplays;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIdUtils;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;

/**
 * What one computer player's script did, for a problem report: a ring of fixed size that overwrites its oldest entry,
 * kept in memory and written out only when the player captures a bug. Recording reads nothing but values the caller
 * already holds and allocates nothing, so a game plays the same with or without it.
 */
public final class AITrace {
	public static final String FILE_NAME = "AiTrace.txt";
	public static final int CAPACITY = 2048;

	public static final int SCRIPT_START = 1;
	public static final int SCRIPT_STOP = 2;
	public static final int SCRIPT_ERROR = 3;
	public static final int ORDER = 4;
	public static final int CAPTAIN_COMMAND = 5;
	public static final int CAPTAIN_STATE = 6;
	public static final int COMBAT = 7;
	public static final int HERO_SKILL = 8;

	/** The flags of an ORDER entry. */
	public static final int FLAG_HERO = 1;
	public static final int FLAG_QUEUED = 2;
	public static final int FLAG_POINT = 4;
	public static final int FLAG_UNIT = 8;

	private final int[] ticks = new int[CAPACITY];
	private final byte[] kinds = new byte[CAPACITY];
	private final int[] a = new int[CAPACITY];
	private final int[] b = new int[CAPACITY];
	private final int[] c = new int[CAPACITY];
	private final int[] d = new int[CAPACITY];
	private final int[] targets = new int[CAPACITY];
	private final float[] x = new float[CAPACITY];
	private final float[] y = new float[CAPACITY];
	private final String[] texts = new String[CAPACITY];
	private int next;
	private int count;
	private long recorded;
	private int errors;

	private boolean stateKnown;
	private int lastAttackSize;
	private int lastDefenseSize;
	private int lastFlags;
	private int lastAttackCombat = -1;
	private int lastDefenseCombat = -1;

	/** How many entries are held now. */
	public int size() {
		return this.count;
	}

	/** How many entries were ever recorded, those the ring has overwritten included. */
	public long recorded() {
		return this.recorded;
	}

	private int slot(final int tick, final int kind) {
		final int at = this.next;
		this.next = (at + 1) % CAPACITY;
		if (this.count < CAPACITY) {
			this.count++;
		}
		this.recorded++;
		this.ticks[at] = tick;
		this.kinds[at] = (byte) kind;
		this.texts[at] = null;
		return at;
	}

	public void script(final int tick, final int kind, final String file, final String function) {
		final int at = slot(tick, kind);
		this.texts[at] = file + " " + function;
	}

	/** An error of the script's thread; only the first ones are kept, a script that fails every tick would fill the ring. */
	public void error(final int tick, final Exception exception) {
		this.errors++;
		if (this.errors <= 20) {
			final int at = slot(tick, SCRIPT_ERROR);
			this.a[at] = this.errors;
			this.texts[at] = exception.getClass().getSimpleName() + ": " + exception.getMessage();
		}
	}

	public void order(final int tick, final int unitHandle, final int unitType, final int orderId, final int flags,
			final int targetHandle, final float targetX, final float targetY) {
		final int at = slot(tick, ORDER);
		this.a[at] = unitHandle;
		this.b[at] = unitType;
		this.c[at] = orderId;
		this.d[at] = flags;
		this.x[at] = targetX;
		this.y[at] = targetY;
		this.targets[at] = targetHandle;
	}

	public void captainCommand(final int tick, final String command, final float cx, final float cy, final int target) {
		final int at = slot(tick, CAPTAIN_COMMAND);
		this.texts[at] = command;
		this.x[at] = cx;
		this.y[at] = cy;
		this.a[at] = target;
	}

	/** The group sizes and goals of the two captains; an entry only when something differs from the last one. */
	public void captainState(final int tick, final int attackSize, final int defenseSize, final int flags,
			final float goalX, final float goalY) {
		if (this.stateKnown && (attackSize == this.lastAttackSize) && (defenseSize == this.lastDefenseSize)
				&& (flags == this.lastFlags)) {
			return;
		}
		this.stateKnown = true;
		this.lastAttackSize = attackSize;
		this.lastDefenseSize = defenseSize;
		this.lastFlags = flags;
		final int at = slot(tick, CAPTAIN_STATE);
		this.a[at] = attackSize;
		this.b[at] = defenseSize;
		this.c[at] = flags;
		this.x[at] = goalX;
		this.y[at] = goalY;
	}

	/** What CaptainInCombat answered; an entry only when the answer changed. */
	public void combat(final int tick, final boolean attackCaptain, final boolean inCombat) {
		final int answer = inCombat ? 1 : 0;
		if (answer == (attackCaptain ? this.lastAttackCombat : this.lastDefenseCombat)) {
			return;
		}
		if (attackCaptain) {
			this.lastAttackCombat = answer;
		}
		else {
			this.lastDefenseCombat = answer;
		}
		final int at = slot(tick, COMBAT);
		this.a[at] = attackCaptain ? 1 : 0;
		this.b[at] = inCombat ? 1 : 0;
	}

	public void heroSkill(final int tick, final int heroHandle, final int skillId, final boolean learned) {
		final int at = slot(tick, HERO_SKILL);
		this.a[at] = heroHandle;
		this.b[at] = skillId;
		this.c[at] = learned ? 1 : 0;
	}

	/** The held entries, oldest first, one line each. */
	public void format(final int player, final StringBuilder out) {
		out.append(String.format(Locale.ROOT, "player %d: %d entries held, %d recorded, %d script errors\n", player,
				this.count, this.recorded, this.errors));
		final int first = (this.next - this.count + CAPACITY) % CAPACITY;
		for (int i = 0; i < this.count; i++) {
			final int at = (first + i) % CAPACITY;
			out.append("tick=").append(this.ticks[at]).append(" p=").append(player).append(' ');
			switch (this.kinds[at]) {
			case SCRIPT_START:
				out.append("script-start ").append(this.texts[at]);
				break;
			case SCRIPT_STOP:
				out.append("script-stop ").append(this.texts[at]);
				break;
			case SCRIPT_ERROR:
				out.append("script-error #").append(this.a[at]).append(' ').append(this.texts[at]);
				break;
			case ORDER:
				formatOrder(at, out);
				break;
			case CAPTAIN_COMMAND:
				out.append("captain-command ").append(this.texts[at]);
				if (!Float.isNaN(this.x[at])) {
					out.append(String.format(Locale.ROOT, " x=%.0f y=%.0f", this.x[at], this.y[at]));
				}
				if (this.a[at] != 0) {
					out.append(" target=").append(this.a[at]);
				}
				break;
			case CAPTAIN_STATE:
				out.append("captain-state attack=").append(this.a[at]).append(" defense=").append(this.b[at])
						.append(" goal=").append((this.c[at] & 1) != 0).append(" retreating=")
						.append((this.c[at] & 2) != 0).append(" home=").append((this.c[at] & 4) != 0);
				if ((this.c[at] & 1) != 0) {
					out.append(String.format(Locale.ROOT, " goal-x=%.0f goal-y=%.0f", this.x[at], this.y[at]));
				}
				break;
			case COMBAT:
				out.append(this.a[at] == 1 ? "captain-in-combat attack=" : "captain-in-combat defense=")
						.append(this.b[at] == 1);
				break;
			case HERO_SKILL:
				out.append("hero-skill hero=").append(this.a[at]).append(" skill=")
						.append(new War3ID(this.b[at]).asStringValue()).append(" learned=").append(this.c[at] == 1);
				break;
			default:
				out.append("unknown");
				break;
			}
			out.append('\n');
		}
	}

	private void formatOrder(final int at, final StringBuilder out) {
		final String name = OrderIdUtils.getStringFromOrderId(this.c[at]);
		final int flags = this.d[at];
		out.append(((flags & FLAG_HERO) != 0) ? "hero-order" : "order").append(" unit=").append(this.a[at])
				.append(" type=").append(new War3ID(this.b[at]).asStringValue()).append(" order=")
				.append(name == null ? Integer.toString(this.c[at]) : name);
		if ((flags & FLAG_UNIT) != 0) {
			out.append(" target-unit=").append(this.targets[at]);
		}
		if ((flags & FLAG_POINT) != 0) {
			out.append(String.format(Locale.ROOT, " x=%.0f y=%.0f", this.x[at], this.y[at]));
		}
		if ((flags & FLAG_QUEUED) != 0) {
			out.append(" queued");
		}
	}

	public static FileHandle file() {
		return GameReplays.folder().child(FILE_NAME);
	}

	/** A new game's first mark: the trace of an earlier game no longer belongs to the report. */
	public static void forget() {
		final FileHandle old = file();
		if (old.exists()) {
			old.delete();
		}
	}

	/** The traces of every computer player of the game, or null when there is none. */
	public static String report(final CSimulation simulation) {
		return report(simulation.getGameTurnTick(), simulation.getGameData().getMaxPlayers(), (index) -> {
			final CPlayer player = simulation.getPlayer(index);
			return (player == null) || (player.getAiScript() == null) ? null
					: player.getAiScript().getController().trace();
		});
	}

	static String report(final int tick, final int players, final IntFunction<AITrace> traces) {
		StringBuilder out = null;
		for (int i = 0; i < players; i++) {
			final AITrace trace = traces.apply(i);
			if (trace == null) {
				continue;
			}
			if (out == null) {
				out = new StringBuilder(1 << 14);
				out.append("AI trace at tick ").append(tick).append("\n");
			}
			trace.format(i, out);
		}
		return out == null ? null : out.toString();
	}

	/** Writes the report of the game's computer players; nothing when there is none. */
	public static boolean write(final CSimulation simulation, final FileHandle file) throws IOException {
		return write(report(simulation), file);
	}

	/** Writes a report taken earlier (from the simulation while it was held); nothing when it is null. */
	public static boolean write(final String text, final FileHandle file) throws IOException {
		if (text == null) {
			return false;
		}
		file.parent().mkdirs();
		try (OutputStream out = file.write(false)) {
			out.write(text.getBytes(StandardCharsets.UTF_8));
		}
		catch (final RuntimeException e) {
			throw new IOException("The AI trace could not be written to " + file.path(), e);
		}
		return true;
	}
}
