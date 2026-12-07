package com.etheller.warsmash.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One window of the game import, as both launchers draw it: a title, a few lines, a bar and up to four buttons. The
 * window says what it says and which button does what; how it looks (the installed game's Classic or Reforged skin,
 * the found game's art, or the launcher's plain look) is the launcher's choice, from {@link #art}.
 */
public final class SetupWindow {
	/** What a button does; the launcher carries it out. */
	public enum Act {
		/** Back to where the player came from: the launcher when a game is installed, else the first window. */
		CANCEL,
		CHOOSE_FOLDER,
		/** The folder the launcher found is not the player's: the picker opens. */
		ANOTHER_FOLDER,
		/** Use the CASC game where it is. */
		CONTINUE,
		/** Make the game data of an old game. */
		IMPORT,
		RETRY,
		CLOSE,
		/** Throws away a stopped build and starts again. */
		START_OVER,
		/** Goes on with a stopped build. */
		RESUME,
		/** The game data is ready: the launcher's home opens. */
		PLAY,
		ASK_DELETE_ORIGINALS,
		KEEP_ORIGINALS,
		DELETE_ORIGINALS,
		/** Shares the log of a failed build. */
		REPORT,
		/** A package or an archive of the game is picked as a file. */
		IMPORT_FILE,
		/** The storage permission is asked for. */
		ALLOW_ACCESS,
		/** The game data in the app's own folder is used. */
		USE_APP_FOLDER
	}

	/** The look of a line. */
	public enum Row {
		/** The game's name: white and large. */
		NAME,
		/** Details of a game: smaller and grey. */
		DETAIL,
		/** A sentence: white, wrapped. */
		TEXT,
		/** What the build is doing now (paused): the heading's colour, small. */
		STATUS
	}

	/** Where the window's art comes from. */
	public enum Art {
		/** Only the installed game data's skin; plain when there is none (the first start, or the game is gone). */
		INSTALLED,
		/** The installed game data's skin, else the art of the game that was found; plain before it is found. */
		FOUND
	}

	/** One step of the setup: its name, the part of it done (0 to 1) and that part as the window says it. */
	public static final class Step {
		public final String label;
		public final double fraction;
		public final String percent;

		Step(final String label, final double fraction, final String percent) {
			this.label = label;
			this.fraction = Math.max(0, Math.min(1, fraction));
			this.percent = percent;
		}

		/** A finished step shows a check mark at the end of its bar. */
		public boolean done() {
			return this.fraction >= 1;
		}
	}

	public static final class Line {
		public final Row row;
		public final String text;

		Line(final Row row, final String text) {
			this.row = row;
			this.text = text;
		}
	}

	public static final class Button {
		public final Act act;
		public final String label;
		public final String tip;
		/** The button of the window's next step: the blue one on the plain look. */
		public final boolean primary;
		/** Buttons stand left and right: the way back on the left, the way on on the right. */
		public final boolean right;
		/** A choice beside the next step's button that is drawn as a gold underlined text, not a button. */
		public final boolean link;

		Button(final Act act, final String label, final String tip, final boolean primary, final boolean right,
				final boolean link) {
			this.act = act;
			this.label = label;
			this.tip = tip;
			this.primary = primary;
			this.right = right;
			this.link = link;
		}
	}

	public final String title;
	public final Art art;
	/** The warning or question mark beside the text of a window that stops the player. */
	public boolean icon;
	private final List<Line> lines = new ArrayList<>();
	private final List<Button> buttons = new ArrayList<>();
	private final List<Step> steps = new ArrayList<>();
	/** The game the window is about, under the title: "Warcraft III Reforged 3.0.1 · English (US)". */
	public String game = "";
	/** The two notes under the steps: what is done and what is left. */
	public String noteLeft = "";
	public String noteRight = "";

	public SetupWindow(final String title, final Art art) {
		this.title = title;
		this.art = art;
	}

	public SetupWindow line(final Row row, final String text) {
		if ((text != null) && !text.isEmpty()) {
			this.lines.add(new Line(row, text));
		}
		return this;
	}

	public SetupWindow icon() {
		this.icon = true;
		return this;
	}

	/** A step of the setup, as a row with its bar; the steps stand one under the other as they start. */
	public SetupWindow step(final String label, final double fraction, final String percent) {
		this.steps.add(new Step(label, fraction, percent == null ? "" : percent));
		return this;
	}

	public SetupWindow game(final String game) {
		this.game = game == null ? "" : game;
		return this;
	}

	public List<Step> steps() {
		return Collections.unmodifiableList(this.steps);
	}

	public SetupWindow notes(final String left, final String right) {
		this.noteLeft = left == null ? "" : left;
		this.noteRight = right == null ? "" : right;
		return this;
	}

	public SetupWindow left(final Act act, final String label, final String tip) {
		this.buttons.add(new Button(act, label, tip, false, false, false));
		return this;
	}

	public SetupWindow left(final Act act, final String label) {
		this.buttons.add(new Button(act, label, null, false, false, false));
		return this;
	}

	/** A button on the right that is not the window's next step, such as the only Cancel of a window. */
	public SetupWindow end(final Act act, final String label) {
		this.buttons.add(new Button(act, label, null, false, true, false));
		return this;
	}

	/**
	 * A choice that is not the window's next step but stands beside it, such as another folder: a text link on the
	 * right, left of the next step's button, so it is added before that button.
	 */
	public SetupWindow link(final Act act, final String label) {
		this.buttons.add(new Button(act, label, null, false, true, true));
		return this;
	}

	public SetupWindow right(final Act act, final String label) {
		return right(act, label, null);
	}

	public SetupWindow right(final Act act, final String label, final String tip) {
		this.buttons.add(new Button(act, label, tip, true, true, false));
		return this;
	}

	public List<Line> lines() {
		return Collections.unmodifiableList(this.lines);
	}

	public List<Button> buttons() {
		return Collections.unmodifiableList(this.buttons);
	}

	public boolean has(final Act act) {
		for (final Button button : this.buttons) {
			if (button.act == act) {
				return true;
			}
		}
		return false;
	}
}
