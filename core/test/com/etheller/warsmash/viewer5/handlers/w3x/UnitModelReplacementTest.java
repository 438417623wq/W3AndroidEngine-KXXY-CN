package com.etheller.warsmash.viewer5.handlers.w3x;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.*;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxModel;
import com.etheller.warsmash.viewer5.handlers.mdx.Sequence;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.PrimaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget.UnitAnimationListenerImpl;
import com.etheller.warsmash.viewer5.handlers.w3x.simthread.*;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilitybuilder.handler.TransformationHandler;
import com.hiveworkshop.rms.parsers.mdlx.MdlxSequence;

class UnitModelReplacementTest {
	private static final int HANDLE = 77;
	private SimThreadMode previousMode;
	private MapViewerSimThread thread;
	private CUnit unit;
	private MdxComplexInstance initial;

	private static class Viewer extends ModelViewer {
		private Viewer() { super(null, null); }
		@Override public TextureMapper baseTextureMapper(ModelInstance instance) { return null; }
		@Override public SceneLightManager createLightManager(boolean simple) { return null; }
	}

	private static CUnit unitWithSameHandle() {
		final CUnit result = TestObjects.allocate(CUnit.class);
		TestObjects.set(result, "handleId", HANDLE);
		return result;
	}

	private MdxComplexInstance attach(CUnit owner, boolean waiting) {
		final MdxModel model = new MdxModel(null, TestObjects.allocate(Viewer.class), ".mdx", null, "unit");
		for (String name : new String[] { "Stand", "Walk", "Morph", "Morph Alternate", "Stand Alternate" }) {
			final MdlxSequence seq = new MdlxSequence();
			seq.name = name;
			seq.flags = name.startsWith("Morph") ? 1 : 0;
			seq.interval[0] = 2000L * model.sequences.size();
			seq.interval[1] = seq.interval[0] + 1000;
			model.sequences.add(new Sequence(seq));
		}
		model.ok = true;
		final MdxComplexInstance instance = new MdxComplexInstance(model);
		instance.sortedNodes = new SkeletalNode[0];
		TestObjects.set(instance, "waiting", waiting);
		final UnitAnimationListenerImpl listener = new UnitAnimationListenerImpl(instance, 200, 400);
		thread.attachAnimationListener(owner, listener);
		thread.seedAnimationTags(owner, listener);
		return instance;
	}

	private void playEvents() {
		final SimFrameRing ring = (SimFrameRing) TestObjects.get(thread, "ring");
		((RenderEventPlayer) TestObjects.get(thread, "player")).playFrame(ring.beginWrite());
	}

	@BeforeEach void setUp() {
		previousMode = SimThreadMode.current();
		SimThreadMode.set(SimThreadMode.SERIAL);
		final War3MapViewer viewer = TestObjects.allocate(War3MapViewer.class);
		TestObjects.set(viewer, "typePrewarm", new MapViewerTypePrewarm());
		thread = new MapViewerSimThread(viewer, null);
		unit = unitWithSameHandle();
		initial = attach(unit, false);
		playEvents();
		assertEquals(0, initial.sequence);
	}

	@AfterEach void tearDown() {
		try {
			if (thread != null) thread.shutdown();
		} finally {
			SimThreadGuard.reset();
			SimThreadMode.set(previousMode);
		}
	}

	@Test void morphAndDelayedReversionRouteToTheLatestModel() {
		final MdxComplexInstance militia = attach(unit, false);
		TransformationHandler.playMorphAnimation(unit, true);
		playEvents();
		assertEquals(2, militia.sequence);
		assertEquals(0, initial.sequence);
		final MdxComplexInstance worker = attach(unit, true);
		TransformationHandler.playMorphAnimation(unit, false);
		playEvents();
		TestObjects.set(worker, "waiting", false);
		worker.modelLoadedObserver.run();
		assertEquals(3, worker.sequence);
		unit.getUnitAnimationListener().playAnimation(false, PrimaryTag.WALK, SequenceUtils.EMPTY, 1, true);
		playEvents();
		assertEquals(1, worker.sequence);
		assertEquals(2, militia.sequence);
		assertFalse(thread.isAwaitingCreationEvents(unit));
	}

	@Test void successiveUpgradesHaveAStandPoseEvenBeforeTheNextEvent() {
		for (int stage = 0; stage < 2; stage++) {
			final MdxComplexInstance building = attach(unit, false);
			assertEquals(0, building.sequence);
			assertFalse(thread.isAwaitingCreationEvents(unit));
			unit.getUnitAnimationListener().playAnimation(false, PrimaryTag.STAND, SequenceUtils.EMPTY, 1, true);
			playEvents();
			assertEquals(0, building.sequence);
		}
	}

	@Test void aDifferentUnitReusingTheHandleStillWaitsForCreation() {
		final CUnit next = unitWithSameHandle();
		next.setUnitAnimationListener(new BufferedAnimationListener((FrameEventSink) TestObjects.get(thread, "sink"), HANDLE));
		final MdxComplexInstance fresh = attach(next, false);
		assertTrue(thread.isAwaitingCreationEvents(next));
		assertEquals(-1, fresh.sequence);
		thread.unitMade(HANDLE, next);
		playEvents();
		assertFalse(thread.isAwaitingCreationEvents(next));
		assertEquals(0, fresh.sequence);
		next.getUnitAnimationListener().playAnimation(false, PrimaryTag.WALK, SequenceUtils.EMPTY, 1, true);
		playEvents();
		assertEquals(1, fresh.sequence);
		assertEquals(0, initial.sequence);
	}
}
