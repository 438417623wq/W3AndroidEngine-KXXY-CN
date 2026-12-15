package com.etheller.warsmash.viewer5.handlers.w3x.rendersim;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.SkeletalNode;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxComplexInstance;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxModel;
import com.etheller.warsmash.viewer5.handlers.mdx.Sequence;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.PrimaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.AnimationTokens.SecondaryTag;
import com.etheller.warsmash.viewer5.handlers.w3x.SequenceUtils;
import com.etheller.warsmash.viewer5.handlers.w3x.rendersim.RenderWidget.UnitAnimationListenerImpl;
import com.hiveworkshop.rms.parsers.mdlx.MdlxModel;
import com.hiveworkshop.rms.parsers.mdlx.MdlxSequence;

class UnitAnimationStateTest {
    static final EnumSet<SecondaryTag> SPELL_THREE = EnumSet.of(SecondaryTag.SPELL, SecondaryTag.THREE);
    static final EnumSet<SecondaryTag> SPELL_FOUR = EnumSet.of(SecondaryTag.SPELL, SecondaryTag.FOUR);

    static class Hero {
        final MdxModel model = new MdxModel(null, TestObjects.allocate(WalkAnimationDistanceTest.ClockViewer.class), ".mdx", null, "Hakuman");
        final MdxComplexInstance instance;
        final UnitAnimationListenerImpl listener;
        final RenderUnit render = TestObjects.allocate(RenderUnit.class);
        Hero(boolean waiting) throws Exception {
            String asset = System.getProperty("warsmash.test.hakuman");
            if (asset != null) {
                for (MdlxSequence sequence : new MdlxModel(ByteBuffer.wrap(Files.readAllBytes(Path.of(asset)))).sequences)
                    model.sequences.add(new Sequence(sequence));
            } else {
                // Sequence metadata of the map's H001; no copyrighted geometry is needed by the clock tests.
                String[] names = {"Stand Ready", "Attack", "Attack Slam", "Spell Two", "Spell Four", "Spell One", "Spell Three", "Stand Channel 1", "Stand", "Walk"};
                int[] starts = {33290,36624,39957,46444,52884,57688,61021,149016,172349,215683};
                int[] ends = {34624,37957,41277,47684,55821,59188,64516,150516,174316,216343};
                for(int i=0; i<names.length; i++) {
                    MdlxSequence s = new MdlxSequence(); s.name=names[i]; s.interval[0]=starts[i]; s.interval[1]=ends[i];
                    s.flags=(i>=1 && i<=6)?1:0; model.sequences.add(new Sequence(s));
                }
            }
            model.ok=true;
            instance=new MdxComplexInstance(model);
            instance.sortedNodes=new SkeletalNode[0];
            TestObjects.set(instance,"waiting",waiting);
            listener=new UnitAnimationListenerImpl(instance,320,420);
            TestObjects.set(render,"unitAnimationListenerImpl",listener);
            TestObjects.set(render,"instance",instance);
        }
        void timeScale(float scale) {
            render.setAnimationTimeScale(scale);
        }
        void loaded() { TestObjects.set(instance,"waiting",false); listener.modelLoaded(); }
        void spellThree() { render.playAnimation("spell three"); }
        float elapsed() { return instance.floatingFrame-model.sequences.get(instance.sequence).getInterval()[0]; }
    }

    @Test void heroSpellSpeedDoesNotDependOnNativeCallOrder() throws Exception {
        Hero before=new Hero(false), after=new Hero(false);
        before.timeScale(6); before.spellThree();
        after.spellThree(); after.timeScale(6);
        before.instance.advanceClock(.125f); after.instance.advanceClock(.125f);
        assertEquals(6,before.instance.sequence); assertEquals(6,after.instance.sequence);
        assertEquals(750,before.elapsed(),.01f); assertEquals(before.elapsed(),after.elapsed(),.01f);
    }
    @Test void crescentSlashKeepsItsNineTimesSpeed() throws Exception {
        Hero hero=new Hero(false);
        hero.timeScale(9); hero.render.playAnimation("spell four"); hero.instance.advanceClock(.25f);
        assertEquals(4,hero.instance.sequence); assertEquals(2250,hero.elapsed(),.01f);
    }
    @Test void scriptScaleSurvivesIndexNamedAndQueuedSequences() throws Exception {
        Hero hero=new Hero(false); hero.timeScale(3);
        hero.render.playAnimation(2); assertEquals(3,hero.instance.getAnimationSpeed());
        hero.listener.playAnimationNamed("Spell Three",null,SPELL_THREE,false);
        assertEquals(3,hero.instance.getAnimationSpeed());
        hero.listener.queueAnimation(PrimaryTag.STAND,SequenceUtils.EMPTY,false);
        hero.instance.sequenceEnded=true; hero.listener.update();
        assertEquals(3,hero.instance.getAnimationSpeed());
    }
    @Test void scriptScaleMultipliesAuthoredAttackSpeedAndCanReset() throws Exception {
        Hero hero=new Hero(false); hero.timeScale(.5f);
        hero.listener.playAnimationWithDuration(true,PrimaryTag.ATTACK,SequenceUtils.EMPTY,.6665f,false);
        assertEquals(1,hero.instance.getAnimationSpeed(),.001f);
        hero.timeScale(1); assertEquals(2,hero.instance.getAnimationSpeed(),.001f);
    }
    @Test void zeroScaleSurvivesSequenceSelection() throws Exception {
        Hero hero=new Hero(false); hero.timeScale(0); hero.spellThree(); hero.instance.advanceClock(.1f);
        assertEquals(0,hero.elapsed());
        hero.timeScale(1); hero.instance.advanceClock(.1f); assertEquals(100,hero.elapsed(),.01f);
    }
    @Test void loopRestartDoesNotDropScriptScale() throws Exception {
        Hero hero=new Hero(false); hero.listener.playAnimation(true,PrimaryTag.STAND,SequenceUtils.EMPTY,1,false);
        hero.timeScale(.5f); hero.instance.sequenceEnded=true; hero.listener.update();
        assertEquals(.5f,hero.instance.getAnimationSpeed());
    }
    @Test void deferredSpellWithoutPrimaryTagIsRestored() throws Exception {
        Hero hero=new Hero(true); hero.spellThree(); hero.loaded();
        assertEquals(6,hero.instance.sequence);
    }
    @Test void deferredSpellKeepsScriptScale() throws Exception {
        Hero hero=new Hero(true); hero.spellThree(); hero.timeScale(6); hero.loaded();
        assertEquals(6,hero.instance.sequence); assertEquals(6,hero.instance.getAnimationSpeed());
    }
    @Test void deferredDurationSpellWithoutPrimaryTagIsRestored() throws Exception {
        Hero hero=new Hero(true);
        hero.listener.playAnimationWithDuration(true,null,SPELL_THREE,.5f,false); hero.loaded();
        assertEquals(6,hero.instance.sequence); assertEquals(6.99f,hero.instance.getAnimationSpeed(),.001f);
    }
    @Test void newerTaggedRequestReplacesStaleWaitingName() throws Exception {
        Hero hero=new Hero(true);
        hero.listener.playAnimationNamed("Spell Four",null,SPELL_FOUR,false); hero.spellThree(); hero.loaded();
        assertEquals(6,hero.instance.sequence);
    }
    @Test void newerIndexRequestReplacesStaleWaitingName() throws Exception {
        Hero hero=new Hero(true);
        hero.listener.playAnimationNamed("Spell Four",null,SPELL_FOUR,false); hero.render.playAnimation(2); hero.loaded();
        assertEquals(2,hero.instance.sequence);
    }
    @Test void updateCannotConsumeQueueBeforeModelLoads() throws Exception {
        Hero hero=new Hero(true); hero.spellThree();
        hero.listener.queueAnimation(PrimaryTag.ATTACK,SequenceUtils.EMPTY,false);
        for(int i=0;i<5;i++) hero.listener.update();
        hero.loaded(); assertEquals(6,hero.instance.sequence);
        hero.instance.sequenceEnded=true; hero.listener.update(); assertEquals(1,hero.instance.sequence);
    }
    @Test void replayCannotConsumeQueueBeforeModelLoads() throws Exception {
        Hero hero=new Hero(true); hero.spellThree();
        hero.listener.queueAnimation(PrimaryTag.ATTACK,SequenceUtils.EMPTY,false);
        hero.instance.sequenceEnded=true; hero.listener.replayEndedAnimation();
        hero.loaded(); assertEquals(6,hero.instance.sequence);
    }
    @Test void queueOnlyIsPreservedOnceAfterLoad() throws Exception {
        Hero hero=new Hero(true); hero.listener.queueAnimation(null,SPELL_THREE,false);
        hero.loaded(); hero.listener.update(); assertEquals(6,hero.instance.sequence);
        hero.instance.sequenceEnded=true; hero.listener.update();
        assertTrue(hero.model.sequences.get(hero.instance.sequence).getPrimaryTags().contains(PrimaryTag.STAND));
    }
    @Test void hideShowDoesNotDiscardSpellOrScale() throws Exception {
        Hero hero=new Hero(false); hero.timeScale(6); hero.spellThree();
        hero.instance.hide(); hero.instance.advanceClock(.1f); assertEquals(0,hero.elapsed());
        hero.instance.show(); hero.instance.advanceClock(.1f); assertEquals(600,hero.elapsed(),.01f);
    }
    @Test void animationPropertyResetCannotConsumeDeferredQueue() throws Exception {
        Hero hero=new Hero(true);
        hero.listener.playAnimationWithDuration(true,null,SPELL_THREE,.5f,false);
        hero.listener.queueAnimation(PrimaryTag.ATTACK,SequenceUtils.EMPTY,false);
        hero.listener.forceResetCurrentAnimation(); hero.loaded();
        assertEquals(6,hero.instance.sequence);
        assertEquals(6.99f,hero.instance.getAnimationSpeed(),.001f);
        hero.instance.sequenceEnded=true; hero.listener.update(); assertEquals(1,hero.instance.sequence);
    }
}
