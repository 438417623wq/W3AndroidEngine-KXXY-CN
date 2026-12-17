package com.etheller.warsmash.parsers.jass;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.parsers.fdf.frames.*;
import com.etheller.interpreter.ast.scope.GlobalScope;
import com.etheller.interpreter.ast.scope.trigger.Trigger;

class FrameUnregisterTest {
    @Test @SuppressWarnings("unchecked") void subtreeIdsBecomeTombstonesAndTriggerReferencesAreRemoved() throws Exception {
        FrameNatives api = TestObjects.allocate(FrameNatives.class);
        FrameKeep keep = new FrameKeep();
        TestObjects.set(api,"keep",keep);
        SimpleFrame panel = new SimpleFrame("panel",null), child = new SimpleFrame("child",panel);
        panel.add(child);
        Class<?>[] signature = {UIFrame.class};
        int panelId = (Integer)TestObjects.call(api,"idOf",signature,panel);
        int childId = (Integer)TestObjects.call(api,"idOf",signature,child);
        ((Set<UIFrame>)TestObjects.get(keep,"layoutDirty")).add(child);
        ((Map<UIFrame,UIFrame>)TestObjects.get(keep,"tooltips")).put(panel,child);
        ((List<UIFrame>)TestObjects.get(keep,"hiddenByScript")).add(child);
        TestObjects.set(api,"lastClicked",child);
        Trigger trigger = new Trigger();
        var event = new FrameNatives.Registration(api,null,trigger,childId,1);
        keep.registrations.put(childId,new ArrayList<>(List.of(event)));
        Set<UIFrame> gone = new HashSet<>();
        FrameKeep.collect(panel, gone);
        TestObjects.call(api,"forgetFrames",new Class<?>[]{Set.class},gone);
        TestObjects.call(api,"forgetFrames",new Class<?>[]{Set.class},gone);
        List<UIFrame> frames = (List<UIFrame>)TestObjects.get(keep,"frames");
        assertNull(frames.get(panelId-1)); assertNull(frames.get(childId-1));
        assertTrue(((Map<?,?>)TestObjects.get(keep,"frameIds")).isEmpty());
        assertTrue(keep.registrations.isEmpty()); assertNull(TestObjects.get(trigger,"events"));
        assertTrue(((Map<?,?>)TestObjects.get(keep,"tooltips")).isEmpty());
        assertTrue(((Set<?>)TestObjects.get(keep,"layoutDirty")).isEmpty());
        assertNull(TestObjects.get(api,"lastClicked"));
        int nextId = (Integer)TestObjects.call(api,"idOf",signature,new SimpleFrame("next",null));
        assertTrue(nextId>childId);
    }
}
