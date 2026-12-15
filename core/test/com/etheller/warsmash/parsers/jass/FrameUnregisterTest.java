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
        for(String field:List.of("frames","hiddenByScript")) TestObjects.set(api,field,new ArrayList<>());
        for(String field:List.of("frameIds","tooltips","textSizeLimits","ranges")) TestObjects.set(api,field,new IdentityHashMap<>());
        for(String field:List.of("scriptFrames","layoutDirty")) TestObjects.set(api,field,new LinkedHashSet<>());
        Map<Integer,List<Object>> registrations = new HashMap<>(); TestObjects.set(api,"registrations",registrations);
        SimpleFrame panel = new SimpleFrame("panel",null), child = new SimpleFrame("child",panel);
        panel.add(child);
        Class<?>[] signature = {UIFrame.class};
        int panelId = (Integer)TestObjects.call(api,"idOf",signature,panel);
        int childId = (Integer)TestObjects.call(api,"idOf",signature,child);
        ((Set<UIFrame>)TestObjects.get(api,"layoutDirty")).add(child);
        ((Map<UIFrame,UIFrame>)TestObjects.get(api,"tooltips")).put(panel,child);
        ((List<UIFrame>)TestObjects.get(api,"hiddenByScript")).add(child);
        TestObjects.set(api,"lastClicked",child);
        Trigger trigger = new Trigger();
        Class<?> type = Class.forName(FrameNatives.class.getName()+"$Registration");
        var constructor = type.getDeclaredConstructor(FrameNatives.class,GlobalScope.class,Trigger.class,int.class,int.class);
        constructor.setAccessible(true);
        Object event = constructor.newInstance(api,null,trigger,childId,1);
        registrations.put(childId,new ArrayList<>(List.of(event)));
        TestObjects.call(api,"unregisterFrameTree",signature,panel);
        TestObjects.call(api,"unregisterFrameTree",signature,panel);
        List<UIFrame> frames = (List<UIFrame>)TestObjects.get(api,"frames");
        assertNull(frames.get(panelId-1)); assertNull(frames.get(childId-1));
        assertTrue(((Map<?,?>)TestObjects.get(api,"frameIds")).isEmpty());
        assertTrue(registrations.isEmpty()); assertNull(TestObjects.get(trigger,"events"));
        assertTrue(((Map<?,?>)TestObjects.get(api,"tooltips")).isEmpty());
        assertTrue(((Set<?>)TestObjects.get(api,"layoutDirty")).isEmpty());
        assertNull(TestObjects.get(api,"lastClicked"));
        int nextId = (Integer)TestObjects.call(api,"idOf",signature,new SimpleFrame("next",null));
        assertTrue(nextId>childId);
    }
}
