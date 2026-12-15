package com.etheller.warsmash.parsers.fdf;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.parsers.fdf.frames.*;
import com.etheller.warsmash.viewer5.*;

class FrameDestructionTest {
    @Test void logicalChildrenHeldOutsideOwnerAreDestroyedAndVisited() {
        GameUI ui = root(); SimpleFrame panel = new SimpleFrame("panel",ui); ui.add(panel);
        TextureFrame owner = new TextureFrame("owner",panel,false,TextureFrame.DEFAULT_TEX_COORDS);
        panel.add(owner);
        SimpleFrame child = new SimpleFrame("child",owner); ui.addAbove(child,owner);
        TextureFrame nested = new TextureFrame("nested",child,false,TextureFrame.DEFAULT_TEX_COORDS);
        child.add(nested);
        SimpleFrame deep = new SimpleFrame("deep",nested); ui.addAbove(deep,nested);
        assertSame(panel,ui.holderOf(child));
        Set<UIFrame> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        ui.destroyFrame(owner,visited::add);
        assertEquals(Set.of(owner,child,nested,deep),visited);
        assertTrue(panel.getChildFrames().isEmpty());
        assertEquals(List.of(panel),ui.getChildFrames());
        for(UIFrame frame:visited) assertNull(frame.getParent());
    }

    private GameUI root() {
        GameUI ui = TestObjects.allocate(GameUI.class);
        for (String field : List.of("nameToFrame","namedByContext","nameStamps")) TestObjects.set(ui,field,new HashMap<>());
        for (String field : List.of("portraitFrames","spriteFrames","focusableFrames","childFrames"))
            TestObjects.set(ui,field,new ArrayList<>());
        return ui;
    }
    @SuppressWarnings("unchecked")
    @Test void nestedPortraitAndNameAliasesAreReleasedOnlyOnce() {
        GameUI ui = root();
        SimpleFrame panel = new SimpleFrame("panel",ui); ui.add(panel);
        SpriteFrame2 portrait = TestObjects.allocate(SpriteFrame2.class);
        TestObjects.set(portrait,"childFrames",new ArrayList<>());
        portrait.setParent(panel); panel.add(portrait);
        SimpleScene scene = TestObjects.allocate(SimpleScene.class);
        int[] disposed = {0};
        TestObjects.set(scene,"lightManager",new SceneLightManager() {
            public void add(SceneLightInstance light) {} public void remove(SceneLightInstance light) {}
            public void update() {} public void dispose() { disposed[0]++; }
        });
        TestObjects.set(portrait,"scene",scene);
        List<SpriteFrame2> portraits = (List<SpriteFrame2>)TestObjects.get(ui,"portraitFrames"); portraits.add(portrait);
        Map<String,UIFrame> names = (Map<String,UIFrame>)TestObjects.get(ui,"nameToFrame"); names.put("alias",portrait);
        Map<String,Map<Integer,UIFrame>> contexts = (Map<String,Map<Integer,UIFrame>>)TestObjects.get(ui,"namedByContext");
        contexts.put("portraitAlias",new HashMap<>(Map.of(1,portrait,2,portrait)));
        TestObjects.set(ui,"addUnder",panel);
        ui.destroyFrame(panel); ui.destroyFrame(panel); portrait.dispose();
        assertEquals(1,disposed[0]); assertTrue(portraits.isEmpty()); assertTrue(names.isEmpty());
        assertTrue(contexts.isEmpty()); assertTrue(ui.getChildFrames().isEmpty());
        assertTrue(panel.getChildFrames().isEmpty(), "panel children should be removed");
        assertNull(portrait.getParent(), "portrait should be detached");
        assertNull(TestObjects.get(ui,"addUnder"));
    }
    @Test void removingOldSameNameFramePreservesReplacement() {
        GameUI ui = root(); SimpleFrame old = new SimpleFrame("same",ui), replacement = new SimpleFrame("same",ui);
        ui.add(old); ui.add(replacement); ui.destroyFrame(old);
        assertSame(replacement,ui.getFrameByName("same",0));
        assertEquals(List.of(replacement),ui.getChildFrames());
    }
}
