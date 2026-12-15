package com.etheller.warsmash.viewer5.handlers.w3x.rendersim;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.ModelInstance;
import com.etheller.warsmash.viewer5.ModelViewer;
import com.etheller.warsmash.viewer5.SceneLightManager;
import com.etheller.warsmash.viewer5.SkeletalNode;
import com.etheller.warsmash.viewer5.TextureMapper;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxModel;
import com.etheller.warsmash.viewer5.handlers.mdx.Sequence;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.PrimaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.SequenceUtils;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget.UnitAnimationListenerImpl;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.CUnit;
import com.hiveworkshop.rms.parsers.mdlx.MdlxSequence;

class WalkAnimationDistanceTest {
    // Only the viewer needs its GL constructor bypassed. The model, instance, sequence selection and clocks are real.
    static class ClockViewer extends ModelViewer {
        private ClockViewer() { super(null, null); }
        @Override public TextureMapper baseTextureMapper(ModelInstance instance) { return null; }
        @Override public SceneLightManager createLightManager(boolean simple) { return null; }
    }

    static final class Walker {
        final MdxModel model = new MdxModel(null, TestObjects.allocate(ClockViewer.class), ".mdx", null, "walk-test");
        final MdxComplexInstance instance;
        final UnitAnimationListenerImpl listener;

        Walker() {
            String[] names = { "Walk", "Walk Fast", "Stand", "Attack", "Spell", "Death" };
            for (int i = 0; i < names.length; i++) {
                MdlxSequence sequence = new MdlxSequence();
                sequence.name = names[i];
                sequence.interval[0] = i * 2000;
                sequence.interval[1] = i * 2000 + 1000;
                sequence.flags = i >= 3 ? 1 : 0;
                model.sequences.add(new Sequence(sequence));
            }
            model.ok = true;
            instance = new MdxComplexInstance(model);
            instance.sortedNodes = new SkeletalNode[0];
            listener = new UnitAnimationListenerImpl(instance, 200, 400);
            listener.playWalkAnimation(true, 200, false);
        }

        void present(float dx, float dy, boolean allowed) {
            listener.updateWalkAnimation(dx, dy, allowed);
        }

        void draw(float wallSeconds, float dx, float dy) {
            present(dx, dy, true);
            instance.updateAnimations(wallSeconds);
            listener.update();
        }

        float phase() { return instance.floatingFrame - model.sequences.get(instance.sequence).getInterval()[0]; }
    }

    @Test void normalWalkingKeepsAuthoredSpeed() {
        Walker walker = new Walker();
        for (int i = 0; i < 20; i++) walker.draw(0.02f, 4, 0);
        assertEquals(400, walker.phase(), 0.01f);
    }

    @Test void networkWaitDoesNotWalkInPlace() {
        Walker walker = new Walker();
        walker.draw(0.1f, 20, 0);
        for (int i = 0; i < 8; i++) walker.draw(0.05f, 0, 0);
        assertEquals(100, walker.phase(), 0.01f);
    }

    @Test void catchUpWalksTheFullDistanceDespiteShortFrame() {
        Walker walker = new Walker();
        walker.draw(0.016f, 60, 80);
        assertEquals(500, walker.phase(), 0.01f);
    }

    @Test void variableFrameTimesAndNetworkBurstsKeepTheSameStrideOverManyLoops() {
        Walker smooth = new Walker();
        Walker network = new Walker();
        for (int i = 0; i < 137; i++) {
            smooth.draw(0.01f, 2, 0);
            smooth.draw(0.02f, 4, 0);
            smooth.draw(0.03f, 6, 0);
            network.draw(0.03f, 0, 0);
            network.draw(0.02f, 0, 0);
            network.draw(0.01f, 12, 0);
        }
        assertEquals(220, smooth.phase(), 0.05f);
        assertEquals(smooth.phase(), network.phase(), 0.05f);
    }

    @Test void runSelectionAndModelScaleRemainEffective() {
        Walker walker = new Walker();
        walker.instance.localScale.set(2, 2, 2);
        walker.listener.playWalkAnimation(true, 600, false);
        walker.draw(0.01f, 160, 0);
        assertEquals(1, walker.instance.sequence);
        assertEquals(200, walker.phase(), 0.01f);
    }

    @Test void explicitAnimationTimeScaleIsNotOverwritten() {
        Walker walker = new Walker();
        walker.instance.setAnimationSpeed(0.5f);
        walker.draw(0.01f, 100, 0);
        assertEquals(250, walker.phase(), 0.01f);
        assertEquals(0.5f, walker.instance.getAnimationSpeed());
    }

    @Test void attackSpellAndDeathIgnorePendingWalkDistance() {
        for (PrimaryTag animation : new PrimaryTag[] { PrimaryTag.ATTACK, null, PrimaryTag.DEATH }) {
            Walker walker = new Walker();
            walker.present(100, 0, true);
            walker.listener.playAnimation(true, animation, animation == null ? SequenceUtils.SPELL : SequenceUtils.EMPTY, 1, false);
            walker.draw(0.1f, 80, 0);
            assertEquals(100, walker.phase(), 0.01f, String.valueOf(animation));
        }
    }

    @Test void scriptSelectedWalkKeepsItsOwnTiming() {
        Walker walker = new Walker();
        walker.listener.playAnimation(true, PrimaryTag.WALK, SequenceUtils.EMPTY, 0.5f, false);
        walker.draw(0.1f, 100, 0);
        assertEquals(50, walker.phase(), 0.01f);
        walker.listener.playWalkAnimation(true, 200, false);
        walker.present(100, 0, false); // a discontinuity is excluded by RenderUnit
        walker.instance.updateAnimations(0.1f);
        assertEquals(100, walker.phase(), 0.01f);
    }

    @Test void stoppedAndResumedWalkDoesNotRestartItsStride() {
        Walker walker = new Walker();
        walker.draw(0.02f, 50, 0);
        walker.listener.playStopAnimation();
        walker.draw(0.1f, 0, 0);
        walker.listener.playWalkAnimation(false, 200, false);
        walker.draw(0.01f, 10, 0);
        assertEquals(300, walker.phase(), 0.01f);
    }

    @Test void pauseDoesNotConsumeMovementAsAnimationTime() {
        Walker walker = new Walker();
        walker.draw(0, 100, 0);
        assertEquals(0, walker.phase());
        walker.draw(0.02f, 4, 0);
        assertEquals(20, walker.phase(), 0.01f);
    }

    @Test void offscreenClockUsesTheSameDistance() {
        Walker walker = new Walker();
        walker.present(30, 40, true);
        walker.instance.advanceClock(0.01f);
        assertEquals(250, walker.phase(), 0.01f);
    }

    @Test void invalidMovementCannotPoisonTheClock() {
        Walker walker = new Walker();
        walker.draw(0.1f, Float.NaN, 0);
        assertEquals(100, walker.phase(), 0.01f);
    }

    @Test void catchUpCanCrossSeveralStridesWithoutLosingDistance() {
        Walker walker = new Walker();
        walker.draw(0.016f, 650, 0);
        assertEquals(250, walker.phase(), 0.01f);
    }

    @Test void realSceneOrderConsumesEachPresentationDistanceOnce() {
        Walker walker = new Walker();
        float[] distances = { 4, 0, 0, 40, 2, 0, 10 };
        float[] wallTimes = { .016f, .04f, .01f, .08f, .02f, .05f, .015f };
        walker.present(0, 0, true);
        for (int i = 0; i < distances.length; i++) {
            walker.instance.updateAnimations(wallTimes[i]);
            // The simulation may run several ticks before RenderUnit presents the position.
            walker.listener.playWalkAnimation(false, 200, false);
            walker.listener.update();
            walker.present(distances[i], 0, true);
        }
        walker.instance.updateAnimations(.002f); // next scene consumes the last displayed distance
        assertEquals(280, walker.phase(), .01f);
        walker.instance.updateAnimations(.1f); // one-shot input cannot be replayed
        assertEquals(380, walker.phase(), .01f);
    }

    @Test void teleportResetsPendingDistanceAndInferredVelocity() {
        Walker walker = new Walker();
        walker.present(100, 0, true);
        RenderUnit render = TestObjects.allocate(RenderUnit.class);
        CUnit unit = TestObjects.allocate(CUnit.class);
        TestObjects.set(unit, "x", 2000f);
        TestObjects.set(unit, "y", 3000f);
        TestObjects.set(render, "simulationUnit", unit);
        TestObjects.set(render, "instance", walker.instance);
        TestObjects.set(render, "location", new float[3]);
        TestObjects.set(render, "lastSimTick", 100);
        TestObjects.set(render, "simRate", 2000f);
        render.repositioned(null); // no splats or terrain are needed for this unit
        walker.instance.updateAnimations(.02f);
        assertEquals(20, walker.phase(), .01f);
        assertEquals(2000, render.getX());
        assertEquals(3000, render.getY());
        assertEquals(-1, TestObjects.get(render, "lastSimTick"));
        assertEquals(0f, TestObjects.get(render, "simRate"));
    }

    @Test void hidingDiscardsOldWalkingDistance() {
        Walker walker = new Walker();
        walker.present(100, 0, true);
        walker.instance.hide();
        walker.instance.advanceClock(.1f);
        assertEquals(0, walker.phase());
        walker.instance.show();
        walker.instance.advanceClock(.02f);
        assertEquals(20, walker.phase(), .01f);
    }

    @Test void deferredModelKeepsMovementAnimationAfterLoading() {
        Walker walker = new Walker();
        TestObjects.set(walker.instance, "waiting", true);
        walker.listener.playWalkAnimation(true, 200, false);
        TestObjects.set(walker.instance, "waiting", false);
        walker.listener.modelLoaded();
        walker.draw(.01f, 50, 0);
        assertEquals(250, walker.phase(), .01f);
    }

    @Test void modelWithoutWalkCanStillRestartItsStandingAnimation() {
        Walker walker = new Walker();
        Sequence stand = walker.model.sequences.get(2);
        walker.model.sequences.clear();
        walker.model.sequences.add(stand);
        walker.listener.playAnimation(true, PrimaryTag.STAND, SequenceUtils.EMPTY, 1, false);
        walker.instance.advanceClock(1.1f);
        assertTrue(walker.instance.sequenceEnded);
        walker.listener.playWalkAnimation(true, 200, false);
        walker.listener.update();
        assertFalse(walker.instance.sequenceEnded);
        assertEquals(0, walker.phase());
    }
}
