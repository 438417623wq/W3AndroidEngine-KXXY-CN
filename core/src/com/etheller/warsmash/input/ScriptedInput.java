package com.etheller.warsmash.input;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.etheller.warsmash.WarsmashGdxMapScreen;
import com.etheller.warsmash.util.Log;

/**
 * Test input: a text file named by the system property {@value #PROPERTY} that a test tool appends lines to while the
 * game runs. Every new line is played through the screen's normal input handlers, one step per frame, so no window
 * focus or operating system input is needed. Lines (upper or lower case):
 * <ul>
 * <li>{@code key NAME}: the key goes down and up; NAME as libGDX {@link Input.Keys} names it, any case (B, Tab, Escape ...),
 * or NUMPAD_0 .. NUMPAD_9 for the numeric keypad</li>
 * <li>{@code click mid}: left click in the middle of the window</li>
 * <li>{@code click X Y}: left click at window pixel X Y, from the top left</li>
 * <li>{@code card COL ROW}: left click on a command card button, from the top left, both from 0</li>
 * </ul>
 */
public final class ScriptedInput {
	public static final String PROPERTY = "warsmash.uiinput";
	private static final int CHECK_FRAMES = 4;

	private final File file;
	private final ArrayDeque<String[]> queue = new ArrayDeque<>();
	private int readLines;
	private int frame;
	private String[] current;
	private int step;
	private int x;
	private int y;

	private ScriptedInput(final File file) {
		this.file = file;
	}

	/** The input of the property, or null when it is not set (the game takes no scripted input). */
	public static ScriptedInput fromProperty() {
		final String path = System.getProperty(PROPERTY);
		return (path == null) || path.isEmpty() ? null : new ScriptedInput(new File(path));
	}

	public void update(final WarsmashGdxMapScreen screen) {
		if (this.current == null) {
			if ((++this.frame % CHECK_FRAMES) == 0) {
				readNewLines();
			}
			this.current = this.queue.poll();
			this.step = 0;
		}
		if (this.current != null) {
			if (play(screen)) {
				this.current = null;
			}
		}
	}

	private void readNewLines() {
		if (!this.file.isFile()) {
			return;
		}
		try {
			final List<String> lines = Files.readAllLines(this.file.toPath(), StandardCharsets.UTF_8);
			for (; this.readLines < lines.size(); this.readLines++) {
				final String line = lines.get(this.readLines).trim();
				if (!line.isEmpty() && !line.startsWith("#")) {
					this.queue.add(line.split("\s+"));
				}
			}
		}
		catch (final IOException exc) {
			Log.error(exc);
		}
	}

	/** One step of the current line; true when it is done. */
	private boolean play(final WarsmashGdxMapScreen screen) {
		final String command = this.current[0].toLowerCase();
		if ("key".equals(command)) {
			final int keycode = keyCode(this.current[1]);
			if (keycode < 0) {
				Log.error("Scripted input: unknown key " + this.current[1]);
				return true;
			}
			if (this.step++ == 0) {
				screen.keyDown(keycode);
				return false;
			}
			screen.keyUp(keycode);
			return true;
		}
		if ("click".equals(command) || "card".equals(command)) {
			if (this.step == 0) {
				if (!resolvePoint(screen)) {
					return true;
				}
				screen.mouseMoved(this.x, this.y);
			}
			else if (this.step == 1) {
				screen.touchDown(this.x, this.y, 0, Input.Buttons.LEFT);
			}
			else {
				screen.touchUp(this.x, this.y, 0, Input.Buttons.LEFT);
				return true;
			}
			this.step++;
			return false;
		}
		Log.error("Scripted input: unknown command " + command);
		return true;
	}

	private static int keyCode(final String name) {
		if ((name.length() == 8) && name.regionMatches(true, 0, "NUMPAD_", 0, 7) && Character.isDigit(name.charAt(7))) {
			return Input.Keys.NUMPAD_0 + (name.charAt(7) - '0');
		}
		for (int keycode = 0; keycode < 256; keycode++) {
			if (name.equalsIgnoreCase(Input.Keys.toString(keycode))) {
				return keycode;
			}
		}
		return -1;
	}

	private boolean resolvePoint(final WarsmashGdxMapScreen screen) {
		final String[] a = this.current;
		if ("card".equals(a[0].toLowerCase())) {
			final int[] out = new int[2];
			if ((a.length < 3) || !screen.commandCardScreenPoint(Integer.parseInt(a[1]), Integer.parseInt(a[2]), out)) {
				Log.error("Scripted input: no visible command card button for " + String.join(" ", a));
				return false;
			}
			this.x = out[0];
			this.y = out[1];
		}
		else if ((a.length >= 3)) {
			this.x = Integer.parseInt(a[1]);
			this.y = Integer.parseInt(a[2]);
		}
		else {
			this.x = Gdx.graphics.getWidth() / 2;
			this.y = Gdx.graphics.getHeight() / 2;
		}
		return true;
	}
}
