package com.etheller.warsmash.compat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import com.etheller.interpreter.ast.value.IntegerJassValue;
import com.etheller.interpreter.ast.value.RealJassValue;
import com.etheller.warsmash.util.Log;

/**
 * The calls a map platform's script language adds that only compute: bit operations, the conversion of a float's bits
 * to and from an integer, a colour packed from its parts, and the string functions the scripts build names with. They
 * need no player, no server and no window, so they answer the same in a game on its own as on the platform.
 */
public final class BitStringFamily implements NativeFamily {
	private static final Set<String> NAMES = Set.of("BitAnd", "BitOr", "BitXor", "BitShiftL", "BitShiftR", "JNI2R",
			"JNR2I", "DzGetColor");

	@Override
	public String id() {
		return "bits";
	}

	@Override
	public boolean provides(final String name) {
		return NAMES.contains(name) || name.startsWith("JNString");
	}

	@Override
	public void register(final CompatContext context) {
		context.add("BitAnd", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Arguments.integer(arguments, 0) & Arguments.integer(arguments, 1)));
		context.add("BitOr", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Arguments.integer(arguments, 0) | Arguments.integer(arguments, 1)));
		context.add("BitXor", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Arguments.integer(arguments, 0) ^ Arguments.integer(arguments, 1)));
		context.add("BitShiftL", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Arguments.integer(arguments, 0) << Arguments.integer(arguments, 1)));
		context.add("BitShiftR", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Arguments.integer(arguments, 0) >>> Arguments.integer(arguments, 1)));
		context.add("JNI2R", (arguments, globalScope, triggerScope) -> RealJassValue
				.of(Float.intBitsToFloat(Arguments.integer(arguments, 0))));
		context.add("JNR2I", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Float.floatToRawIntBits((float) Arguments.real(arguments, 0))));
		context.add("DzGetColor", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(((Arguments.integer(arguments, 0) & 0xFF) << 24) | ((Arguments.integer(arguments, 1) & 0xFF) << 16)
						| ((Arguments.integer(arguments, 2) & 0xFF) << 8) | (Arguments.integer(arguments, 3) & 0xFF)));
		registerStrings(context);
	}

	private static void registerStrings(final CompatContext context) {
		context.add("JNStringLength", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Arguments.string(arguments, 0).length()));
		context.add("JNStringTrim", (arguments, globalScope, triggerScope) -> Arguments
				.text(Arguments.string(arguments, 0).trim()));
		context.add("JNStringTrimStart", (arguments, globalScope, triggerScope) -> {
			final String value = Arguments.string(arguments, 0);
			int start = 0;
			while ((start < value.length()) && (value.charAt(start) <= ' ')) {
				start++;
			}
			return Arguments.text(value.substring(start));
		});
		context.add("JNStringTrimEnd", (arguments, globalScope, triggerScope) -> {
			final String value = Arguments.string(arguments, 0);
			int end = value.length();
			while ((end > 0) && (value.charAt(end - 1) <= ' ')) {
				end--;
			}
			return Arguments.text(value.substring(0, end));
		});
		context.add("JNStringContains", (arguments, globalScope, triggerScope) -> Arguments.boolValue(
				Arguments.string(arguments, 0).contains(Arguments.string(arguments, 1))));
		context.add("JNStringPos", (arguments, globalScope, triggerScope) -> IntegerJassValue
				.of(Arguments.string(arguments, 0).indexOf(Arguments.string(arguments, 1))));
		context.add("JNStringCount", (arguments, globalScope, triggerScope) -> {
			final String value = Arguments.string(arguments, 0);
			final String part = Arguments.string(arguments, 1);
			int count = 0;
			if (!part.isEmpty()) {
				for (int at = value.indexOf(part); at >= 0; at = value.indexOf(part, at + part.length())) {
					count++;
				}
			}
			return IntegerJassValue.of(count);
		});
		context.add("JNStringSub", (arguments, globalScope, triggerScope) -> {
			final String value = Arguments.string(arguments, 0);
			final int start = Math.max(0, Math.min(value.length(), Arguments.integer(arguments, 1)));
			final int length = Math.max(0, Arguments.integer(arguments, 2));
			return Arguments.text(value.substring(start, (int) Math.min(value.length(), (long) start + length)));
		});
		context.add("JNStringInsert", (arguments, globalScope, triggerScope) -> {
			final String value = Arguments.string(arguments, 0);
			final int at = Math.max(0, Math.min(value.length(), Arguments.integer(arguments, 1)));
			return Arguments.text(value.substring(0, at) + Arguments.string(arguments, 2) + value.substring(at));
		});
		context.add("JNStringReplace", (arguments, globalScope, triggerScope) -> {
			final String old = Arguments.string(arguments, 1);
			return Arguments.text(old.isEmpty() ? Arguments.string(arguments, 0)
					: Arguments.string(arguments, 0).replace(old, Arguments.string(arguments, 2)));
		});
		context.add("JNStringReverse", (arguments, globalScope, triggerScope) -> Arguments
				.text(new StringBuilder(Arguments.string(arguments, 0)).reverse().toString()));
		context.add("JNStringSplit", (arguments, globalScope, triggerScope) -> {
			final String separator = Arguments.string(arguments, 1);
			final int index = Arguments.integer(arguments, 2);
			if (separator.isEmpty() || (index < 0)) {
				return Arguments.text("");
			}
			final String[] parts = Arguments.string(arguments, 0).split(Pattern.quote(separator), -1);
			return Arguments.text(index < parts.length ? parts[index] : "");
		});
		context.add("JNStringRegex", (arguments, globalScope, triggerScope) -> {
			final int group = Arguments.integer(arguments, 2);
			try {
				final Matcher matcher = Pattern.compile(Arguments.string(arguments, 1))
						.matcher(Arguments.string(arguments, 0));
				if (matcher.find() && (group >= 0) && (group <= matcher.groupCount())) {
					final String found = matcher.group(group);
					return Arguments.text(found == null ? "" : found);
				}
			}
			catch (final PatternSyntaxException error) {
				Log.info("JNStringRegex: " + error.getDescription());
			}
			return Arguments.text("");
		});
		context.add("JNStringToBase64", (arguments, globalScope, triggerScope) -> Arguments.text(Base64.getEncoder()
				.encodeToString(Arguments.string(arguments, 0).getBytes(StandardCharsets.UTF_8))));
		context.add("JNStringFromBase64", (arguments, globalScope, triggerScope) -> {
			try {
				return Arguments.text(new String(
						Base64.getDecoder().decode(Arguments.string(arguments, 0).trim()), StandardCharsets.UTF_8));
			}
			catch (final IllegalArgumentException error) {
				return Arguments.text("");
			}
		});
	}
}
