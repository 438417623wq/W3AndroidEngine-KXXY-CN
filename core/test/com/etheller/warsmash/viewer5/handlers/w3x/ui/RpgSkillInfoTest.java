package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.input.touch.TouchSettings;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityDataUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.AbilityUI;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability.IconUI;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CSimulation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityDisableType;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbilityGenericDoNothing;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.blight.CAbilityBlight;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.combat.CAbilityColdArrows;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.hero.CAbilityHero;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.orders.OrderIds;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.players.CPlayer;

class RpgSkillInfoTest {
	private static final War3ID SKILL_A = War3ID.fromString("A001");
	private static final War3ID SKILL_B = War3ID.fromString("A002");
	private static final War3ID SKILL_C = War3ID.fromString("A003");
	private static final War3ID SKILL_D = War3ID.fromString("A004");
	private static final War3ID SKILL_E = War3ID.fromString("A005");
	private static final War3ID EXTRA = War3ID.fromString("E001");
	private static final long HOLD_NANOS = 450_000_000L;
	private static final int POINTER = 7;
	private static final float SLOT_X = 130f;
	private static final float SLOT_Y = 130f;

	@Test
	void activeSkillPrefersCommandTextAndNormalizesWarcraftFormatting() {
		final Fixture fixture = new Fixture(SKILL_A);
		final RecordingSkillButton button = fixture.learnWithButton(SKILL_A, 0, false);
		TestObjects.set(button, "tip", " |cffffcc00Current spell|r ");
		TestObjects.set(button, "uberTip", " |CFF00FF00Damage|R|nSecond line|NThird line ");

		assertInfo(fixture.info(0), "Current spell", "Damage\nSecond line\nThird line");
	}

	@Test
	void unlearnedUsesLearnIconAndPassiveUsesItsCurrentLevelWithoutBorrowingButtons() {
		final Fixture fixture = new Fixture(SKILL_A, SKILL_B, SKILL_C);
		final CAbilityBlight passive = new CAbilityBlight(200, SKILL_B, SKILL_B, true, 0f, 0f, 1f);
		fixture.hero.getAbilities().add(passive);
		fixture.learnWithButton(SKILL_C, 0, false);

		assertInfo(fixture.info(0), "Command A003", "Command body A003");
		assertNull(fixture.info(1));
		passive.setLevel(null, fixture.hero, 2);
		assertNull(fixture.info(1));
		assertNull(fixture.info(2));
	}

	@Test
	void pagesKeepExtraAndSubmenuDescriptionsSeparateFromHeroSlots() {
		final Fixture fixture = new Fixture(SKILL_A, SKILL_B, SKILL_C, SKILL_D, SKILL_E);
		final RecordingSkillButton extra = fixture.learnWithButton(EXTRA, 0, false);
		assertInfo(fixture.info(0), "Command E001", "Command body E001");
		TestObjects.set(fixture.rpg, "skillPage", 1);
		assertNull(fixture.info(0));
		assertNull(fixture.info(1));
		assertNull(fixture.info(2));

		TestObjects.set(fixture.rpg, "skillPage", 0);
		fixture.ui.subMenuOrderIdStack.add(900001);
		TestObjects.set(extra, "abilityHandleId", 9999); // Submenu commands need not belong to the hero.
		assertInfo(fixture.info(0), "Command E001", "Command body E001");
		assertNull(fixture.info(1), "An empty submenu slot must not fall back to an unlearned hero skill");
		TestObjects.set(extra, "tip", "");
		TestObjects.set(extra, "uberTip", null);
		assertNull(fixture.info(0), "A submenu command without text must not borrow the hero's description");
	}

	@Test
	void missingUnitSlotOrDescriptionReturnsNull() {
		final Fixture fixture = new Fixture(SKILL_A);
		assertNull(fixture.rpg.skillInfo(null, 0));
		assertNull(fixture.info(-1));
		assertNull(fixture.info(4));
		assertNull(fixture.info(1));
		fixture.abilityUis.clear();
		assertNull(fixture.info(0));
		fixture.skillUi(SKILL_A, 0);
		TestObjects.set(fixture.abilityUis.get(SKILL_A), "learnIconUI",
				new IconUI(null, null, 0, 0, "|cffffffff|r", " |n ", '\0'));
		assertNull(fixture.info(0), "Formatting without content is not a description");
	}

	@Test
	void holdThresholdIncludes450MillisecondsAndExcludesDragging() {
		assertFalse(MeleeUIRpg.isSkillInfoHold(0L, false));
		assertFalse(MeleeUIRpg.isSkillInfoHold(HOLD_NANOS - 1L, false));
		assertTrue(MeleeUIRpg.isSkillInfoHold(HOLD_NANOS, false));
		assertTrue(MeleeUIRpg.isSkillInfoHold(HOLD_NANOS + 1L, false));
		assertFalse(MeleeUIRpg.isSkillInfoHold(HOLD_NANOS, true));
		assertFalse(MeleeUIRpg.isSkillInfoHold(Long.MAX_VALUE, true));
	}

	@Test
	void finishingHoldSuppressesBothClicksButShortPressAndDragStillCastIncludingAutocast() {
		for (final boolean autocast : new boolean[] { false, true }) {
			final Fixture fixture = new Fixture(SKILL_A);
			final RecordingSkillButton button = fixture.learnWithButton(SKILL_A, 0, autocast);
			fixture.finish(HOLD_NANOS, false);
			fixture.finish(HOLD_NANOS + 1L, false);
			assertTrue(button.clicks.isEmpty(), "Inspecting must neither cast nor toggle autocast: " + autocast);
			assertFalse((Boolean) TestObjects.get(fixture.rpg, "spellPending"));

			fixture.finish(HOLD_NANOS - 1L, false);
			assertEquals(Collections.singletonList(Input.Buttons.LEFT), button.clicks);
			fixture.finish(HOLD_NANOS, true);
			assertEquals(Arrays.asList(Input.Buttons.LEFT, Input.Buttons.LEFT), button.clicks);
		}
	}

	@Test
	void explicitAutocastButtonStillWorksAfterInspectingAValidDescription() {
		final Fixture fixture = new Fixture(SKILL_A, SKILL_B);
		final RecordingSkillButton autocast = fixture.learnWithButton(SKILL_A, 0, true);
		final RecordingSkillButton ordinary = fixture.learnWithButton(SKILL_B, 1, false);
		fixture.finish(HOLD_NANOS, false);
		assertTrue(autocast.clicks.isEmpty());
		assertTrue(fixture.rpg.toggleSkillAutocast(fixture.hero, 0));
		assertEquals(Collections.singletonList(Input.Buttons.RIGHT), autocast.clicks);
		assertFalse(fixture.rpg.toggleSkillAutocast(fixture.hero, 1));
		assertTrue(ordinary.clicks.isEmpty());
		assertFalse(fixture.rpg.toggleSkillAutocast(null, 0));
	}

	@Test
	void holdWithoutDescriptionRetainsAutocastToggle() {
		final Fixture fixture = new Fixture(SKILL_A);
		final RecordingSkillButton button = fixture.learnWithButton(SKILL_A, 0, true);
		TestObjects.set(button, "tip", null);
		TestObjects.set(button, "uberTip", null);
		fixture.abilityUis.clear();
		assertNull(fixture.info(0));
		fixture.finish(HOLD_NANOS, false);
		assertEquals(Collections.singletonList(Input.Buttons.RIGHT), button.clicks);
	}

	@Test
	void pointerUpConsumesStationaryHoldWithoutAnyRenderOrMove() throws ReflectiveOperationException {
		withActiveRpgInput(() -> {
			for (final boolean autocast : new boolean[] { false, true }) {
				final Fixture fixture = new Fixture(SKILL_A);
				final RecordingSkillButton button = fixture.learnWithButton(SKILL_A, 0, autocast);
				fixture.beginHold();
				assertTrue(fixture.release(SLOT_X, false));
				assertTrue(button.clicks.isEmpty());
				fixture.assertGestureCleared();
			}
		});
	}

	@Test
	void pointerUpRecognizesFinalDragWithoutAnIntermediateFrame() throws ReflectiveOperationException {
		withActiveRpgInput(() -> {
			final Fixture fixture = new Fixture(SKILL_A);
			final RecordingSkillButton button = fixture.learnWithButton(SKILL_A, 0, true);
			fixture.beginHold();
			assertTrue(fixture.release(SLOT_X + 80f, false));
			assertEquals(Collections.singletonList(Input.Buttons.LEFT), button.clicks,
					"A drag ending after the hold threshold must still cast, not inspect or toggle autocast");
			fixture.assertGestureCleared();
		});
	}

	@Test
	void pointerUpCancelsShortPressAndIgnoresLateUp() throws ReflectiveOperationException {
		withActiveRpgInput(() -> {
			final Fixture cancelled = new Fixture(SKILL_A);
			final RecordingSkillButton cancelledButton = cancelled.learnWithButton(SKILL_A, 0, true);
			cancelled.beginHold();
			TestObjects.set(cancelled.rpg, "actionDownAt", System.nanoTime());
			assertTrue(cancelled.release(SLOT_X, true));
			assertTrue(cancelledButton.clicks.isEmpty(), "CANCEL must not cast or toggle autocast");
			cancelled.assertGestureCleared();
			assertFalse(cancelled.release(SLOT_X, false), "A late UP must not revive the cancelled skill");
			assertTrue(cancelledButton.clicks.isEmpty());
		});
	}

	@Test
	void menuButtonHeroSkillResolvesAndClicksInsteadOfDimming() {
		final Fixture fixture = new Fixture(SKILL_A);
		final RecordingSkillButton menuBtn = fixture.learnWithButton(SKILL_A, 0, false);
		TestObjects.set(menuBtn, "menuButton", true);
		TestObjects.set(menuBtn, "orderId", 852595);

		assertEquals(menuBtn, fixture.rpg.resolveSkillButton(fixture.hero, 0));
		fixture.finish(0L, false);
		assertEquals(Collections.singletonList(Input.Buttons.LEFT), menuBtn.clicks);
	}

	@Test
	void duplicateAliasAbilitySkipsUnmappedFirstInstance() {
		final Fixture fixture = new Fixture(SKILL_A);
		// First instance has no command card button (e.g. hidden/disabled helper sharing alias).
		final CAbility hidden = new CAbilityGenericDoNothing(SKILL_A, SKILL_A, 50);
		hidden.setDisabled(true, CAbilityDisableType.PLAYER);
		fixture.hero.getAbilities().add(hidden);
		final RecordingSkillButton activeBtn = fixture.learnWithButton(SKILL_A, 0, false);

		assertEquals(activeBtn, fixture.rpg.resolveSkillButton(fixture.hero, 0));
		assertNotNull(fixture.rpg.resolveHeroSkillAbility(fixture.hero, 0));
		assertEquals(activeBtn.getAbilityHandleId(),
				fixture.rpg.resolveHeroSkillAbility(fixture.hero, 0).getHandleId());
	}

	@Test
	void visualShadeAndDirectCastFallbackDistinguishUnlearnedDisabledPassiveAndActive() {
		final Fixture fixture = new Fixture(SKILL_A, SKILL_B);
		// Unlearned -> dimmed 0.38f
		assertEquals(0.38f, MeleeUIRpg.skillVisualShade(null, null), 0.001f);

		// Learned passive -> full brightness 1.0f, no direct cast order
		final CAbilityBlight passive = new CAbilityBlight(201, SKILL_A, SKILL_A, true, 0f, 0f, 1f);
		fixture.hero.getAbilities().add(passive);
		assertEquals(1f, MeleeUIRpg.skillVisualShade(null, passive), 0.001f);
		assertEquals(0, MeleeUIRpg.extractDirectCastOrderId(passive));

		// Learned active displaced from commandCard -> full brightness 1.0f + valid direct cast order
		final CAbilityColdArrows active = TestObjects.allocate(CAbilityColdArrows.class);
		TestObjects.set(active, "handleId", 202);
		TestObjects.set(active, "alias", SKILL_B);
		fixture.hero.getAbilities().add(active);
		assertEquals(1f, MeleeUIRpg.skillVisualShade(null, active), 0.001f);
		assertEquals(OrderIds.coldarrowstarg, MeleeUIRpg.extractDirectCastOrderId(active));

		// Disabled learned active -> dimmed 0.45f + direct cast suppressed
		active.setDisabled(true, CAbilityDisableType.PLAYER);
		assertEquals(0.45f, MeleeUIRpg.skillVisualShade(null, active), 0.001f);
		assertEquals(0, MeleeUIRpg.extractDirectCastOrderId(active));
	}

	@Test
	void passiveClassificationUsesAbilityCategory() {
		final CAbilityBlight passive = new CAbilityBlight(203, SKILL_A, SKILL_A, true, 0f, 0f, 1f);
		assertTrue(MeleeUIRpg.isPassiveAbility(passive));
		final CAbilityColdArrows active = new CAbilityColdArrows(SKILL_B, SKILL_B, 204);
		assertFalse(MeleeUIRpg.isPassiveAbility(active));
	}

	@Test
	void failedQuickCastCancelsLingeringActiveCommandSoCommandCardIsNotLocked() throws ReflectiveOperationException {
		withActiveRpgInput(() -> {
			final Fixture fixture = new Fixture(SKILL_A);
			final CAbility lingering = new CAbilityGenericDoNothing(SKILL_A, SKILL_A, 300);
			final CommandCardIcon button = new CommandCardIcon("skill", null, null) {
				@Override
				public void onClick(final int btn) {
					// Simulate a unit-target skill entering activeCommand targeting state with no valid targets nearby.
					fixture.ui.activeCommand = lingering;
					fixture.ui.activeCommandUnit = null;
				}
			};
			fixture.hero.getAbilities().add(lingering);
			TestObjects.set(button, "abilityHandleId", lingering.getHandleId());
			TestObjects.set(button, "orderId", 900300);
			fixture.ui.commandCard[2][0] = button;

			fixture.finish(0L, false);
			assertNull(fixture.ui.activeCommand, "Failed quick-cast must cancel activeCommand instead of locking skills");
		});
	}

	private static void assertInfo(final MeleeUIRpg.SkillInfo info, final String title, final String body) {
		assertNotNull(info);
		assertEquals(title, info.title);
		assertEquals(body, info.body);
	}

	private static void withActiveRpgInput(final Runnable action) throws ReflectiveOperationException {
		final Field installed = TouchInputRouter.class.getDeclaredField("installed");
		installed.setAccessible(true);
		final Object previous = installed.get(null);
		final Field options = GameOptions.class.getDeclaredField("current");
		options.setAccessible(true);
		final Object previousOptions = options.get(null);
		try {
			final GameOptions defaults = TestObjects.allocate(GameOptions.class);
			TestObjects.set(defaults, "values", new HashMap<String, Integer>());
			options.set(null, defaults);
			installed.set(null, new TouchInputRouter(TouchSettings.defaults(1f, ControlScheme.RPG), () -> 0L, false));
			action.run();
		}
		finally {
			installed.set(null, previous);
			options.set(null, previousOptions);
		}
	}

	private static final class RecordingSkillButton extends CommandCardIcon {
		final List<Integer> clicks = new ArrayList<>();

		RecordingSkillButton() {
			super("skill", null, null);
		}

		@Override
		public void onClick(final int button) {
			this.clicks.add(button);
		}
	}

	private static final class Fixture {
		final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
		final CUnit hero = TestObjects.allocate(CUnit.class);
		final Map<War3ID, AbilityUI> abilityUis = new HashMap<>();
		final MeleeUIRpg rpg;
		int nextHandleId = 100;

		Fixture(final War3ID... skills) {
			final AbilityDataUI abilityData = TestObjects.allocate(AbilityDataUI.class);
			TestObjects.set(abilityData, "rawcodeToUI", this.abilityUis);
			// An ability the game has not built yet is looked up by the alias its rawcode stands for.
			TestObjects.set(abilityData, "unbuiltAbilityAliases", new HashMap<War3ID, String>());
			final War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
			TestObjects.set(viewer, "abilityDataUI", abilityData);
			viewer.simulation = TestObjects.allocate(CSimulation.class);
			TestObjects.set(viewer.simulation, "units", Collections.emptyList());
			TestObjects.set(this.ui, "war3MapViewer", viewer);
			TestObjects.set(this.ui, "commandCard",
					new CommandCardIcon[MeleeUI.COMMAND_CARD_HEIGHT][MeleeUI.COMMAND_CARD_WIDTH]);
			TestObjects.set(this.ui, "subMenuOrderIdStack", new ArrayList<Integer>());
			TestObjects.set(this.hero, "abilities", new ArrayList<CAbility>());
			TestObjects.set(this.hero, "life", 100f);
			this.hero.getAbilities().add(new CAbilityHero(1, Arrays.asList(skills)));
			for (int i = 0; i < skills.length; i++) {
				skillUi(skills[i], i);
			}
			final CPlayer player = TestObjects.allocate(CPlayer.class);
			TestObjects.set(player, "heroes", Collections.singletonList(this.hero));
			TestObjects.set(this.ui, "localPlayer", player);
			TestObjects.set(this.ui, "scriptDialogs", Collections.emptyList());
			this.ui.userControlEnabled = true;
			this.ui.userUIEnabled = true;
			this.rpg = new MeleeUIRpg(this.ui);
			TestObjects.set(this.rpg, "unit", 720f);
			TestObjects.set(this.rpg, "layoutHeight", 720);
		}

		void skillUi(final War3ID id, final int slot) {
			final int x = slot % MeleeUI.COMMAND_CARD_WIDTH;
			final int y = slot / MeleeUI.COMMAND_CARD_WIDTH;
			final AbilityUI abilityUi = TestObjects.allocate(AbilityUI.class);
			TestObjects.set(abilityUi, "learnIconUI",
					new IconUI(null, null, x, y, "Learn " + id, "Learn body " + id, '\0'));
			TestObjects.set(abilityUi, "onIconUIs", Arrays.asList(
					new IconUI(null, null, x, y, "Level 1 " + id, "Body 1 " + id, '\0'),
					new IconUI(null, null, x, y, "Level 2 " + id, "Body 2 " + id, '\0')));
			this.abilityUis.put(id, abilityUi);
		}

		RecordingSkillButton learnWithButton(final War3ID id, final int x, final boolean autocast) {
			final CAbility ability = new CAbilityGenericDoNothing(id, id, this.nextHandleId++);
			this.hero.getAbilities().add(ability);
			final RecordingSkillButton button = new RecordingSkillButton();
			TestObjects.set(button, "abilityHandleId", ability.getHandleId());
			TestObjects.set(button, "orderId", 900000 + ability.getHandleId());
			TestObjects.set(button, "autoCastOrderId", autocast ? 900999 : 0);
			TestObjects.set(button, "tip", "Command " + id);
			TestObjects.set(button, "uberTip", "Command body " + id);
			this.ui.commandCard[2][x] = button;
			return button;
		}

		MeleeUIRpg.SkillInfo info(final int slot) {
			return this.rpg.skillInfo(this.hero, slot);
		}

		void finish(final long heldNanos, final boolean dragged) {
			TestObjects.call(this.rpg, "finishSkillAction", new Class<?>[] { int.class, float.class, float.class,
					boolean.class, long.class, boolean.class, float.class, float.class, CUnit.class },
					0, SLOT_X, SLOT_Y, dragged, heldNanos, false, 0f, 0f, null);
		}

		void beginHold() {
			assertTrue(this.rpg.isActive());
			final Enum<?> currentKind = (Enum<?>) TestObjects.get(this.rpg, "actionKind");
			final Object skillKind = Arrays.stream(currentKind.getDeclaringClass().getEnumConstants())
					.filter(kind -> ((Enum<?>) kind).name().equals("SKILL")).findFirst().get();
			TestObjects.call(this.rpg, "beginAction",
					new Class<?>[] { int.class, currentKind.getDeclaringClass(), int.class, float.class, float.class },
					POINTER, skillKind, 0, SLOT_X, SLOT_Y);
			TestObjects.set(this.rpg, "actionDownAt", System.nanoTime() - HOLD_NANOS);
		}

		boolean release(final float x, final boolean cancel) {
			return this.rpg.pointerUp(POINTER, x, 720f - SLOT_Y, cancel);
		}

		void assertGestureCleared() {
			assertEquals(Integer.MIN_VALUE, TestObjects.get(this.rpg, "actionPointer"));
			assertEquals("NONE", ((Enum<?>) TestObjects.get(this.rpg, "actionKind")).name());
			assertEquals(-1, TestObjects.get(this.rpg, "actionIndex"));
			assertFalse((Boolean) TestObjects.get(this.rpg, "actionDragged"));
			assertFalse((Boolean) TestObjects.get(this.rpg, "aimWorldValid"));
			assertNull(TestObjects.get(this.rpg, "aimLockedEnemy"));
		}
	}
}
