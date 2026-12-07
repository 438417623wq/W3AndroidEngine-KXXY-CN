package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.etheller.interpreter.ast.function.JassFunction;
import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.value.BooleanJassValue;
import com.etheller.interpreter.ast.value.HandleJassType;
import com.etheller.interpreter.ast.value.HandleJassValue;
import com.etheller.interpreter.ast.value.IntegerJassValue;
import com.etheller.interpreter.ast.value.JassValue;
import com.etheller.interpreter.ast.value.RealJassValue;
import com.etheller.warsmash.parsers.jass.Jass2.CommonEnvironment;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.HandleIdAllocator;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.buff.ABBuff;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.generic.CBuff;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.projectile.CAbilityProjectile;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.projectile.CAbilityProjectileListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.projectile.CJassProjectile;
import java.util.HashMap;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.trigger.enumtypes.CEffectType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityPointTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.targeting.AbilityTarget;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.projectile.CAbilityCollisionProjectileListener;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.projectile.CCollisionProjectile;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.combat.projectile.CPseudoProjectile;

/**
 * The collision and pseudo projectile natives read their arguments in the order the script declares them: the hit
 * counts, the radii and the intervals arrive where the declaration puts them.
 */
class ProjectileNativeArgumentsTest {
	/** Takes the projectile calls and keeps their numbers. */
	private static final class RecordingSimulation extends CSimulation {
		RecordingSimulation() {
			super(null, 0, 0, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
					null);
		}

		List<String> calls;
		final HandleIdAllocator allocator = new HandleIdAllocator();

		@Override
		public HandleIdAllocator getHandleIdAllocator() {
			return this.allocator;
		}

		@Override
		public CAbilityProjectile createProjectile(final CUnit source, final War3ID spellAlias, final float launchX,
				final float launchY, final float launchFacing, final Float speed, final Boolean homing,
				final AbilityTarget target, final CAbilityProjectileListener projectileListener) {
			this.calls.add("projectile " + spellAlias.getValue() + " " + launchX + " " + launchY + " " + speed + " "
					+ homing + " " + target.getX() + " " + target.getY());
			return null;
		}

		@Override
		public CJassProjectile createProjectile(final CUnit source, final War3ID spellAlias, final float launchX,
				final float launchY, final float launchFacing, final Float speed, final Boolean homing,
				final AbilityTarget target) {
			this.calls.add("jass " + spellAlias.getValue() + " " + launchX + " " + launchY + " " + launchFacing + " "
					+ speed + " " + homing + " " + target.getX() + " " + target.getY());
			return null;
		}

		@Override
		public CCollisionProjectile createCollisionProjectile(final CUnit source, final War3ID spellAlias,
				final float launchX, final float launchY, final float launchFacing, final Float speed,
				final Boolean homing, final AbilityTarget target, final int maxHits, final int hitsPerTarget,
				final float startingRadius, final float finalRadius, final float collisionInterval,
				final CAbilityCollisionProjectileListener projectileListener, final boolean provideCounts) {
			this.calls.add("collision " + spellAlias.getValue() + " " + speed + " " + homing + " " + maxHits + " "
					+ hitsPerTarget + " " + startingRadius + " " + finalRadius + " " + collisionInterval + " "
					+ provideCounts);
			return null;
		}

		@Override
		public CPseudoProjectile createPseudoProjectile(final CUnit source, final War3ID spellAlias,
				final CEffectType effectType, final int effectArtIndex, final float launchX, final float launchY,
				final float launchFacing, final float speed, final float projectileStepInterval,
				final int projectileArtSkip, final boolean homing, final AbilityTarget target, final int maxHits,
				final int hitsPerTarget, final float startingRadius, final float finalRadius,
				final CAbilityCollisionProjectileListener projectileListener, final boolean provideCounts) {
			this.calls.add("pseudo " + spellAlias.getValue() + " " + effectArtIndex + " " + speed + " " + homing + " "
					+ maxHits + " " + hitsPerTarget + " " + startingRadius + " " + finalRadius + " "
					+ projectileStepInterval + " " + projectileArtSkip + " " + provideCounts);
			return null;
		}
	}

	private static Path declarations() {
		for (final String candidate : new String[] { "../resources/Scripts/abilitiesCommon.j",
				"resources/Scripts/abilitiesCommon.j", "../../resources/Scripts/abilitiesCommon.j" }) {
			final Path path = Paths.get(candidate);
			if (Files.exists(path)) {
				return path;
			}
		}
		throw new IllegalStateException("abilitiesCommon.j not found");
	}

	/** The parameter names and types of a native as the script declares them. */
	private static List<String[]> declared(final String nativeName) throws Exception {
		final Pattern pattern = Pattern.compile("native " + nativeName + " takes (.*) returns");
		for (final String line : Files.readAllLines(declarations(), StandardCharsets.UTF_8)) {
			final Matcher matcher = pattern.matcher(line);
			if (matcher.find()) {
				final List<String[]> parameters = new ArrayList<>();
				for (final String part : matcher.group(1).split(",")) {
					parameters.add(part.trim().split("\\s+"));
				}
				return parameters;
			}
		}
		throw new IllegalStateException(nativeName + " is not declared");
	}


	private static final class Outcome {
		final List<String> calls;
		final JassValue result;

		Outcome(final List<String> calls, final JassValue result) {
			this.calls = calls;
			this.result = result;
		}
	}

	private static Outcome invoke(final String nativeName) throws Exception {
		final RecordingSimulation simulation = TestObjects.allocate(RecordingSimulation.class);
		TestObjects.set(simulation, "calls", new ArrayList<String>());
		TestObjects.set(simulation, "allocator", new HandleIdAllocator());
		final JassProgram program = new JassProgram();
		final GlobalScope globals = program.getGlobalScope();
		final CommonEnvironment environment = TestObjects.allocate(CommonEnvironment.class);
		TestObjects.set(environment, "jassProgramVisitor", program);
		TestObjects.set(environment, "simulation", simulation);
		final java.lang.reflect.Constructor<ProjectileBuffNatives> constructor = ProjectileBuffNatives.class
				.getDeclaredConstructor(CommonEnvironment.class);
		constructor.setAccessible(true);
		final ProjectileBuffNatives natives = constructor.newInstance(environment);
		for (int attempt = 0;; attempt++) {
			try {
				natives.register();
				break;
			}
			catch (final RuntimeException exc) {
				final String message = String.valueOf(exc.getMessage());
				if (!message.startsWith("Unknown type: ") || (attempt > 400)) {
					throw exc;
				}
				globals.loadTypeDefinition(message.substring("Unknown type: ".length()), "handle");
			}
		}
		final HandleJassType handle = globals.getHandleType("handle");
		final CUnit unit = TestObjects.allocate(CUnit.class);
		TestObjects.set(unit, "abilities", new ArrayList<>());
		final List<JassValue> arguments = new ArrayList<>();
		for (final String[] parameter : declared(nativeName)) {
			final String type = parameter[0];
			final String name = parameter[1];
			switch (name) {
			case "castId":
				arguments.add(IntegerJassValue.of(4));
				break;
			case "projectileId":
			case "spellAlias":
			case "buffId":
				arguments.add(IntegerJassValue.of(0x41424344));
				break;
			case "level":
				arguments.add(IntegerJassValue.of(3));
				break;
			case "effectArtIndex":
				arguments.add(IntegerJassValue.of(2));
				break;
			case "speed":
				arguments.add(RealJassValue.of(900));
				break;
			case "launchX":
				arguments.add(RealJassValue.of(5));
				break;
			case "launchY":
				arguments.add(RealJassValue.of(6));
				break;
			case "launchFacing":
				arguments.add(RealJassValue.of(70));
				break;
			case "duration":
				arguments.add(RealJassValue.of(12.5));
				break;
			case "homing":
			case "showIcon":
			case "showFx":
			case "showTimedLifeBar":
			case "explode":
				arguments.add(BooleanJassValue.TRUE);
				break;
			// the opposite of what a buff gets when the script says nothing
			case "leveled":
				arguments.add(BooleanJassValue.TRUE);
				break;
			case "positive":
			case "dispellable":
			case "playSfx":
				arguments.add(BooleanJassValue.FALSE);
				break;
			case "maxHits":
				arguments.add(IntegerJassValue.of(7));
				break;
			case "hitsPerTarget":
				arguments.add(IntegerJassValue.of(3));
				break;
			case "startingRadius":
				arguments.add(RealJassValue.of(11.5));
				break;
			case "endingRadius":
				arguments.add(RealJassValue.of(22.5));
				break;
			case "collisionInterval":
				arguments.add(RealJassValue.of(0.25));
				break;
			case "projectileStepInterval":
				arguments.add(RealJassValue.of(0.5));
				break;
			case "projectileArtSkip":
				arguments.add(IntegerJassValue.of(5));
				break;
			case "provideCounts":
				arguments.add(BooleanJassValue.TRUE);
				break;
			case "casterUnit":
			case "sourceUnit":
			case "source":
				arguments.add(new HandleJassValue(handle, unit));
				break;
			case "sourceLocation":
				arguments.add(new HandleJassValue(handle, new AbilityPointTarget(1, 2)));
				break;
			case "target":
			case "targetUnit":
				arguments.add(new HandleJassValue(handle,
						type.equals("location") ? new AbilityPointTarget(30, 40) : unit));
				break;
			case "sourceAbility":
			case "sourceAbilLocalStore":
				arguments.add(new HandleJassValue(handle, new HashMap<String, Object>()));
				break;
			case "onLaunch":
			case "onPreHits":
			case "canHitTarget":
			case "onHit":
			case "onAddAction":
			case "onRemoveAction":
			case "onExpireAction":
			case "onTickAction":
			case "onDeathAction":
			case "artType":
			case "whichEffectType":
				// code, boolexpr and effecttype parameters: a script may pass nothing for them
				arguments.add(null);
				break;
			default:
				throw new IllegalStateException(nativeName + ": the test does not know the parameter " + name);
			}
		}
		final JassFunction function = program.getJassNativeManager().getUndeclaredNative(nativeName);
		assertNotNull(function, nativeName);
		final JassValue result = function.call(arguments, globals, null);
		return new Outcome(simulation.calls, result);
	}

	private static String run(final String nativeName) throws Exception {
		final Outcome outcome = invoke(nativeName);
		assertEquals(1, outcome.calls.size(), nativeName);
		return outcome.calls.get(0);
	}

	/** A buff the native made: the flags and the duration are the ones the script declared. */
	private static CBuff buff(final String nativeName) throws Exception {
		final Outcome outcome = invoke(nativeName);
		final CBuff buff = (CBuff) ((HandleJassValue) outcome.result).visit(
				com.etheller.interpreter.ast.value.visitor.ObjectJassValueVisitor.getInstance());
		assertNotNull(buff, nativeName);
		return buff;
	}

	private static void assertFlags(final String nativeName, final boolean dispellable) throws Exception {
		final ABBuff buff = (ABBuff) buff(nativeName);
		assertEquals(true, buff.isLeveled(), nativeName + " leveled");
		assertEquals(false, buff.isPositive(), nativeName + " positive");
		if (dispellable) {
			assertEquals(false, buff.isDispellable(), nativeName + " dispellable");
		}
		assertEquals(0x41424344, buff.getAlias().getValue(), nativeName + " alias");
	}

	@Test
	void locationTargetedCollisionProjectile() throws Exception {
		assertEquals("collision 1094861636 900.0 true 7 3 11.5 22.5 0.25 true",
				run("CreateLocationTargetedCollisionProjectile"));
	}

	@Test
	void unitTargetedCollisionProjectile() throws Exception {
		assertEquals("collision 1094861636 900.0 true 7 3 11.5 22.5 0.25 true",
				run("CreateUnitTargetedCollisionProjectile"));
	}

	@Test
	void locationTargetedPseudoProjectile() throws Exception {
		assertEquals("pseudo 1094861636 2 900.0 true 7 3 11.5 22.5 0.5 5 true",
				run("CreateLocationTargetedPseudoProjectile"));
	}

	@Test
	void unitTargetedPseudoProjectile() throws Exception {
		assertEquals("pseudo 1094861636 2 900.0 true 7 3 11.5 22.5 0.5 5 true",
				run("CreateUnitTargetedPseudoProjectile"));
	}

	@Test
	void plainProjectiles() throws Exception {
		assertEquals("projectile 1094861636 1.0 2.0 900.0 true 30.0 40.0",
				run("CreateLocationTargetedProjectile"));
		assertEquals("projectile 1094861636 1.0 2.0 900.0 true 0.0 0.0", run("CreateUnitTargetedProjectile"));
		assertEquals("jass 1094861636 5.0 6.0 70.0 900.0 true 0.0 0.0", run("CreateJassProjectile"));
	}

	@Test
	void buffsKeepTheFlagsTheScriptGives() throws Exception {
		assertFlags("CreatePassiveBuff", false);
		assertFlags("CreateTimedArtBuff", true);
		assertFlags("CreateTimedBuff", true);
		assertFlags("CreateTimedTickingBuff", true);
		assertFlags("CreateTimedTickingPausedBuff", true);
		assertFlags("CreateTimedTickingPostDeathBuff", true);
	}

	@Test
	void buffsKeepTheirDuration() throws Exception {
		for (final String name : new String[] { "CreateTimedArtBuff", "CreateTimedBuff", "CreateTimedTickingBuff",
				"CreateTimedTickingPausedBuff", "CreateTimedTickingPostDeathBuff", "CreateTimedTargetingBuff",
				"CreateTimedLifeBuff", "CreateStunBuff" }) {
			assertEquals(12.5f, buff(name).getDurationMax(), 0.0001f, name);
		}
	}

	@Test
	void otherBuffsAreMade() throws Exception {
		assertNotNull(buff("CreateTargetingBuff"));
		assertNotNull(buff("CreateTimedTargetingBuff"));
		assertNotNull(buff("CreateTimedLifeBuff"));
		assertNotNull(buff("CreateStunBuff"));
		final Outcome destructable = invoke("CreateDestructableBuff");
		assertNotNull(((HandleJassValue) destructable.result).visit(
				com.etheller.interpreter.ast.value.visitor.ObjectJassValueVisitor.getInstance()));
	}
}