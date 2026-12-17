package com.etheller.warsmash.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.interpreter.ast.value.IntegerJassValue;
import com.etheller.interpreter.ast.value.visitor.StringJassValueVisitor;
import com.etheller.warsmash.util.NativeGapSink;

/** The board itself: what it lets a map declare, what it computes, and what a call without code answers. */
class CompatModuleTest {
	private final JassProgram program = new JassProgram();

	private JassValue call(final String name, final JassValue... arguments) {
		return this.program.jassNativeManager.getUndeclaredNative(name).call(List.of(arguments),
				this.program.globalScope, null);
	}

	@Test void declaresTheFamiliesAndNothingElse() {
		assertTrue(CompatModule.provides("DzGetColor"));
		assertTrue(CompatModule.provides("EXExecuteScript"));
		assertTrue(CompatModule.provides("JNStringLength"));
		assertTrue(CompatModule.provides("JNObjectUserSetInt"));
		assertTrue(CompatModule.provides("BitAnd"));
		assertTrue(CompatModule.provides("RequestExtraIntegerData"));
		assertTrue(CompatModule.provides("X_RefreshCommandBar"));
		// The bare prefix is no native, and an "X_" call with no meaning here stays undeclared.
		assertFalse(CompatModule.provides("Dz"));
		assertFalse(CompatModule.provides("X_WriteMemory"));
		assertFalse(CompatModule.provides("SomethingElse"));
	}

	@Test void computesWhatOnlyNeedsArithmetic() {
		CompatModule.registerNatives(this.program, null, null);
		final IntegerJassValue and = (IntegerJassValue) call("BitAnd", IntegerJassValue.of(7),
				IntegerJassValue.of(3));
		assertEquals(3, and.getValue());
		assertEquals("enUS", call("DzGetLocale").visit(StringJassValueVisitor.getInstance()));
		assertEquals("bc", call("JNStringReverse", com.etheller.interpreter.ast.value.StringJassValue.of("cb"))
				.visit(StringJassValueVisitor.getInstance()));
	}

	@Test void aCallWithoutCodeAnswersItsDeclaredType() {
		CompatModule.registerNatives(this.program, null, null);
		assertEquals("", call("EXExecuteScript", com.etheller.interpreter.ast.value.StringJassValue.of("x"))
				.visit(StringJassValueVisitor.getInstance()));
	}

	@Test void switchingOffAndBackOnOnlyAffectsNewGames() {
		final String previous = System.clearProperty(CompatModule.MODE_PROPERTY);
		final List<String> families = List.of("BitAnd", "DzGetLocale", "EXGetUnitAbility", "X_RefreshCommandBar");
		try {
			CompatModule.registerNatives(this.program, null, null);
			final CompatReport first = CompatReport.none();
			NativeGapSink.set(first::missing);
			System.setProperty(CompatModule.MODE_PROPERTY, "off");
			final JassProgram disabled = new JassProgram();
			CompatModule.install(disabled, null, null);
			NativeGapSink.report("DzMissingWhileOff");
			assertFalse(first.json().contains("DzMissingWhileOff"));
			final JassProgram withoutReport = new JassProgram();
			CompatModule.registerNatives(withoutReport, null, null);
			System.setProperty(CompatModule.MODE_PROPERTY, "on");
			final JassProgram restored = new JassProgram();
			CompatModule.registerNatives(restored, null, null);
			for (final String name : families) {
				assertNotNull(this.program.jassNativeManager.getUndeclaredNative(name), name);
				assertNull(disabled.jassNativeManager.getUndeclaredNative(name), name);
				assertNull(withoutReport.jassNativeManager.getUndeclaredNative(name), name);
				assertNotNull(restored.jassNativeManager.getUndeclaredNative(name), name);
			}
		}
		finally {
			NativeGapSink.set(null);
			if (previous == null) {
				System.clearProperty(CompatModule.MODE_PROPERTY);
			}
			else {
				System.setProperty(CompatModule.MODE_PROPERTY, previous);
			}
		}
	}

	@Test void strictModeEndsAtTheFirstCallWithoutCode() {
		System.setProperty(CompatModule.MODE_PROPERTY, "strict");
		try {
			CompatModule.registerNatives(this.program, null, null);
			assertThrows(IllegalStateException.class,
					() -> call("EXExecuteScript", com.etheller.interpreter.ast.value.StringJassValue.of("x")));
		}
		finally {
			System.clearProperty(CompatModule.MODE_PROPERTY);
		}
	}

	@Test void aKnownMapGetsItsOwnProfile() {
		assertEquals("kk-legion", CompatProfiles.forMap("军团战争 5").id());
		assertEquals("kk-zombie", CompatProfiles.forMap("我在僵尸岛搜打撤").id());
		assertEquals("generic", CompatProfiles.forMap("some map nobody has seen").id());
		assertEquals("generic", CompatProfiles.forMap(null).id());
		// A profile with no families named takes them all, and lets a call without code answer nothing.
		final MapProfile profile = CompatProfiles.forMap("some map nobody has seen");
		assertTrue(profile.allows("dz"));
		assertTrue(profile.allows("x"));
		assertTrue(profile.stubsAllowed());
		assertFalse(profile.strict().stubsAllowed());
	}
}
