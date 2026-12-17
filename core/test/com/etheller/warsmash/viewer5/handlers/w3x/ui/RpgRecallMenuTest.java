package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.Preferences;
import com.etheller.warsmash.viewer5.handlers.w3x.ui.MeleeUIRpg.Rect;

class RpgRecallMenuTest {
    private final RpgRecallMenu menu = new RpgRecallMenu();
    private final Map<String,Object> values = new HashMap<>();
    private int writes;
    private final Preferences prefs = (Preferences) Proxy.newProxyInstance(Preferences.class.getClassLoader(),
            new Class<?>[]{Preferences.class}, (instance, method, args) -> {
        switch (method.getName()) {
        case "putBoolean": case "putFloat": this.values.put((String)args[0], args[1]); return instance;
        case "getBoolean": return this.values.getOrDefault(args[0], args[1]);
        case "remove": this.values.remove(args[0]); return null;
        case "flush": this.writes++; return null;
        default: throw new AssertionError(method);
        }
    });
    private void open(boolean restricted) {
        this.menu.layout(1280,720);
        this.menu.open(this.prefs,"map:1",null,20.25f,-60.5f,restricted);
    }
    private int tap(Rect row) {
        this.menu.down(1,row.cx(),row.cy());
        return this.menu.up(1,row.cx(),row.cy(),false);
    }
    @Test void allModesAreDirectTapsAndManualClearsChatForOnlyThisMap() {
        this.values.put("map:2:chat",true);
        for (int choice : new int[]{2,0,1}) {
            open(false);
            assertTrue(this.menu.matches("map:1"));
            assertFalse(this.menu.matches("other:1"));
            int actual=tap(this.menu.rows[choice]);
            assertEquals(choice,actual);
            assertNotNull(this.menu.save(this.prefs,actual));
            assertFalse(this.menu.visible());
            assertEquals(choice==2,this.values.containsKey("map:1:chat"));
            if (choice==0) {
                assertEquals(20.25f,this.values.get("map:1:x"));
                assertEquals(-60.5f,this.values.get("map:1:y"));
                assertEquals(true,this.values.get("map:1:manual"));
            }
        }
        assertEquals(Map.of("map:2:chat",true),this.values);
        assertEquals(3,this.writes);
    }
    @Test void restrictedMatchDoesNotOverwriteSinglePlayerPreferences() {
        this.values.put("map:1:manual",true);
        open(true);
        this.menu.save(this.prefs,0);
        this.menu.save(this.prefs,1);
        assertTrue(this.menu.visible());
        this.menu.save(this.prefs,2);
        assertFalse(this.menu.visible());
        assertEquals(Map.of("map:1:manual",true),this.values);
        assertEquals(0,this.writes);
    }
    @Test void ignoresCancelledDraggedOrAdditionalTouchesAndCapturesDismissal() {
        open(false);
        Rect r=this.menu.rows[0];
        this.menu.down(1,r.cx(),r.cy());
        assertEquals(-2,this.menu.up(1,r.cx(),r.cy(),true));
        this.menu.down(1,r.cx(),r.cy());
        assertTrue(this.menu.moved(1,0,0));
        assertEquals(-2,this.menu.up(1,r.cx(),r.cy(),false));
        this.menu.down(1,r.cx(),r.cy());
        this.menu.down(2,r.cx(),r.cy());
        assertEquals(-2,this.menu.up(1,r.cx(),r.cy(),false));
        assertEquals(-2,this.menu.up(2,r.cx(),r.cy(),false));
        assertEquals(-1,tap(this.menu.close));
        this.menu.down(3,0,0);
        assertEquals(-1,this.menu.up(3,0,0,false));
        this.menu.down(4,r.cx(),r.cy());
        this.menu.dismiss();
        assertTrue(this.menu.owns(4));
        assertEquals(-2,this.menu.up(4,r.cx(),r.cy(),false));
        assertEquals(0,this.writes);
    }
    @Test void choicesFitPhoneTabletAndPortraitWithoutOverlap() {
        open(false);
        for(int[] size:new int[][]{{800,480},{2400,1080},{1024,768},{720,1280}}) {
            this.menu.layout(size[0],size[1]);
            Rect p=this.menu.panel;
            assertTrue(p.x>=0 && p.y>=0 && p.x+p.w<=size[0] && p.y+p.h<=size[1]);
            float top=this.menu.close.y;
            for(Rect r:this.menu.rows) {
                assertTrue(p.contains(r.x,r.y) && p.contains(r.x+r.w,r.y+r.h));
                assertTrue(r.y+r.h<top);
                top=r.y;
            }
        }
    }
}
