package com.etheller.warsmash.parsers.jass;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.compat.CompatModule;
import com.etheller.warsmash.parsers.fdf.frames.*;
import com.etheller.interpreter.ast.util.JassProgram;
import com.etheller.interpreter.ast.function.ConvertedConstant;
import com.etheller.interpreter.ast.value.*;
import com.etheller.interpreter.ast.value.visitor.*;

class PlatformFramesTest {
    private FrameNatives api(JassProgram program) throws Exception {
        FrameNatives api = TestObjects.allocate(FrameNatives.class);
        TestObjects.set(api, "program", program);
        TestObjects.set(api, "frames", new ArrayList<UIFrame>());
        TestObjects.set(api, "frameIds", new IdentityHashMap<UIFrame, Integer>());
        program.globalScope.registerHandleType("framehandle");
        program.globalScope.registerHandleType("framepointtype");
        return api;
    }
    private void alias(FrameNatives api, String name, String target, boolean result, int[] frames, int... points) throws Exception {
        TestObjects.call(api, "platformAlias", new Class<?>[] {String.class, String.class, boolean.class, int[].class, int[].class},
                name, target, result, frames, points);
    }
    @Test void createdFrameUsesStableIntegerIdAndConvertsParentAndPriority() throws Exception {
        JassProgram program = new JassProgram();
        FrameNatives api = api(program);
        SimpleFrame parent = new SimpleFrame("parent", null), child = new SimpleFrame("child", parent);
        int parentId = (Integer) TestObjects.call(api, "idOf", new Class<?>[] { UIFrame.class }, parent);
        program.jassNativeManager.createNative("BlzCreateFrame", (args, globals, scope) -> {
            assertSame(parent, args.get(1).visit(ObjectJassValueVisitor.getInstance()));
            assertEquals(0, args.get(2).visit(IntegerJassValueVisitor.getInstance()));
            assertEquals(42, args.get(3).visit(IntegerJassValueVisitor.getInstance()));
            return new HandleJassValue(globals.getHandleType("framehandle"), child);
        });
        alias(api, "DzCreateFrame", "BlzCreateFrame", true, new int[] {1});
        var create = program.jassNativeManager.getUndeclaredNative("DzCreateFrame");
        var args = List.<JassValue>of(new StringJassValue("template"), IntegerJassValue.of(parentId), IntegerJassValue.of(42));
        int id = create.call(args, program.globalScope, null).visit(IntegerJassValueVisitor.getInstance());
        assertTrue(id > parentId);
        assertEquals(id, create.call(args, program.globalScope, null).visit(IntegerJassValueVisitor.getInstance()));
        assertInstanceOf(IntegerJassValue.class, args.get(1));
    }
    @Test void pointsAreTypedAndInvalidFrameIdsBecomeNull() throws Exception {
        JassProgram program = new JassProgram();
        FrameNatives api = api(program);
        program.jassNativeManager.createNative("BlzFrameSetPoint", (args, globals, scope) -> {
            assertNull(args.get(0).visit(ObjectJassValueVisitor.getInstance()));
            assertNull(args.get(2).visit(ObjectJassValueVisitor.getInstance()));
            assertEquals(4, ((ConvertedConstant) args.get(1).visit(ObjectJassValueVisitor.getInstance())).getValue());
            assertEquals(8, ((ConvertedConstant) args.get(3).visit(ObjectJassValueVisitor.getInstance())).getValue());
            return null;
        });
        alias(api, "DzFrameSetPoint", "BlzFrameSetPoint", false, new int[] {0, 2}, 1, 3);
        program.jassNativeManager.getUndeclaredNative("DzFrameSetPoint").call(List.of(
                IntegerJassValue.of(-1), IntegerJassValue.of(4), IntegerJassValue.of(100), IntegerJassValue.of(8),
                RealJassValue.of(0), RealJassValue.of(0)), program.globalScope, null);
    }
    @Test void dzClickAndHoverEventsUseTheirOwnNumbering() {
        assertEquals(1, FrameNatives.platformEvent(1));
        assertEquals(4, FrameNatives.platformEvent(4));
        assertEquals(10, FrameNatives.platformEvent(11));
        assertEquals(11, FrameNatives.platformEvent(12));
        assertEquals(13, FrameNatives.platformEvent(14));
        assertEquals(16, FrameNatives.platformEvent(15));
        assertEquals(-1, FrameNatives.platformEvent(5));
        assertEquals(-1, FrameNatives.platformEvent(13));
    }
    @Test void offlineRequestsKeepTheirDeclaredTypesAndDoNotReportSuccess() throws Exception {
        JassProgram program = new JassProgram();
        CompatModule.registerNatives(program, null, null);
        assertSame(IntegerJassValue.ZERO, program.jassNativeManager.getUndeclaredNative("RequestExtraIntegerData").call(List.of(), program.globalScope, null));
        assertSame(BooleanJassValue.FALSE, program.jassNativeManager.getUndeclaredNative("RequestExtraBooleanData").call(List.of(), program.globalScope, null));
        assertEquals("", program.jassNativeManager.getUndeclaredNative("RequestExtraStringData").call(List.of(), program.globalScope, null).visit(StringJassValueVisitor.getInstance()));
        assertEquals(0.0, program.jassNativeManager.getUndeclaredNative("RequestExtraRealData").call(List.of(), program.globalScope, null).visit(RealJassValueVisitor.getInstance()));
    }
}
