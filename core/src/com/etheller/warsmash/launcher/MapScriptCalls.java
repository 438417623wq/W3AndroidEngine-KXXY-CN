package com.etheller.warsmash.launcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.etheller.warsmash.datasources.DataSource;
import com.etheller.warsmash.parsers.w3x.War3Map;

/**
 * The functions a map's script calls that neither the game data's common.j and blizzard.j nor the script itself
 * declare: a map made with a newer game version calls natives the older data lacks, and the script cannot run.
 */
final class MapScriptCalls {
	private static final String[] LIBRARIES = { "Scripts\\common.j", "Scripts\\blizzard.j" };
	private static final String[] MAP_SCRIPTS = { "war3map.j", "Scripts\\war3map.j" };
	private static final Pattern DECLARATION = Pattern
			.compile("(?m)^[ \\t]*(?:constant[ \\t]+)?(?:native|function)[ \\t]+([A-Za-z_]\\w*)");
	private static final Pattern CALL = Pattern.compile("(?<![\\w$])([A-Za-z_]\\w*)[ \\t]*\\(");
	private static final Set<String> KEYWORDS = new HashSet<>(
			Arrays.asList("if", "elseif", "exitwhen", "return", "and", "or", "not", "call", "set", "then", "while"));

	private static DataSource cachedFor;
	private static Set<String> cached;

	private MapScriptCalls() {
	}

	/** The first function the map calls without it being declared anywhere; null when none or when it cannot be told. */
	static String undefined(final DataSource data, final War3Map map) {
		final Set<String> declared = libraryNames(data);
		if (declared.isEmpty()) {
			return null;
		}
		for (final String script : MAP_SCRIPTS) {
			if (!map.has(script)) {
				continue;
			}
			final String text = text(map, script);
			if (text == null) {
				return null;
			}
			return firstUndefined(text, declared);
		}
		return null;
	}

	static String firstUndefined(final String script, final Set<String> declared) {
		final String code = withoutStringsAndComments(script);
		final Set<String> own = names(code);
		final Matcher call = CALL.matcher(code);
		while (call.find()) {
			final String name = call.group(1);
			if (!KEYWORDS.contains(name) && !declared.contains(name) && !own.contains(name)) {
				return name;
			}
		}
		return null;
	}

	static Set<String> names(final String code) {
		final Set<String> names = new HashSet<>();
		final Matcher declaration = DECLARATION.matcher(code);
		while (declaration.find()) {
			names.add(declaration.group(1));
		}
		return names;
	}

	private static synchronized Set<String> libraryNames(final DataSource data) {
		if (cachedFor == data) {
			return cached;
		}
		final Set<String> names = new HashSet<>();
		boolean complete = true;
		for (final String library : LIBRARIES) {
			final String text = data.has(library) ? text(data, library) : null;
			if (text == null) {
				complete = false;
				break;
			}
			names.addAll(names(withoutStringsAndComments(text)));
		}
		cachedFor = data;
		cached = complete ? names : new HashSet<>();
		return cached;
	}

	private static String text(final DataSource source, final String file) {
		try (InputStream stream = source.getResourceAsStream(file)) {
			if (stream == null) {
				return null;
			}
			final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			final byte[] buffer = new byte[16384];
			int read;
			while ((read = stream.read(buffer)) != -1) {
				bytes.write(buffer, 0, read);
			}
			return new String(bytes.toByteArray(), StandardCharsets.ISO_8859_1);
		}
		catch (final IOException e) {
			return null;
		}
	}

	/** The script with its comments and the contents of its string literals blanked, line breaks kept. */
	static String withoutStringsAndComments(final String script) {
		final StringBuilder out = new StringBuilder(script.length());
		boolean string = false;
		boolean comment = false;
		for (int i = 0; i < script.length(); i++) {
			final char c = script.charAt(i);
			if (c == '\n' || c == '\r') {
				// JASS string literals may continue over line breaks
				comment = false;
				out.append(c);
			}
			else if (comment) {
				out.append(' ');
			}
			else if (string) {
				if (c == '\\' && (i + 1 < script.length())) {
					out.append("  ");
					i++;
				}
				else {
					string = c != '"';
					out.append(c == '"' ? '"' : ' ');
				}
			}
			else if (c == '/' && (i + 1 < script.length()) && script.charAt(i + 1) == '/') {
				comment = true;
				out.append(' ');
			}
			else {
				string = c == '"';
				out.append(c);
			}
		}
		return out.toString();
	}
}
