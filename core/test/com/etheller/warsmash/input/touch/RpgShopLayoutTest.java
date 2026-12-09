package com.etheller.warsmash.input.touch;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class RpgShopLayoutTest {
    @Test void coordinatesSurviveSavingAndDoNotMoveOtherControls() {
        for(String id:List.of(RpgHudLayout.MOD_NPC,RpgHudLayout.MOD_SHOP)) {
            RpgHudLayout layout=RpgHudLayout.defaultLayout().withShopCenter(id,2400,1080,.5f,.5f);
            layout=RpgHudLayout.read(layout.toJson());
            float[] r=new float[4]; geometry(layout,id,2400,1080,r);
            assertEquals(1200,r[0]+r[2]/2,.01f); assertEquals(540,r[1]+r[3]/2,.01f);
            assertEquals(0,layout.module(RpgHudLayout.MOD_COMBAT).dx);
            assertEquals(0,layout.module(id.equals(RpgHudLayout.MOD_NPC)?RpgHudLayout.MOD_SHOP:RpgHudLayout.MOD_NPC).dx);
        }
    }
    @Test void buttonCoordinatesUseTopOrigin() {
        RpgHudLayout layout=RpgHudLayout.defaultLayout().withShopCenter(RpgHudLayout.MOD_NPC,1920,1080,.3f,.2f);
        float[] r=new float[4]; layout.npcGeometry(1920,1080,r);
        assertEquals(576,r[0]+r[2]/2,.01f); assertEquals(864,r[1]+r[3]/2,.01f);
    }
    @Test void draggingAndScalingAtEdgesKeepsEntirePanelInsideScreen() {
        for(float[] size:List.of(new float[]{2400,1080},new float[]{1920,1080},new float[]{1024,768}))
        for(String id:List.of(RpgHudLayout.MOD_NPC,RpgHudLayout.MOD_SHOP))
        for(float scale:new float[]{.65f,1f,1.45f})
        for(float edge:new float[]{0,1}) {
            RpgHudLayout layout=RpgHudLayout.defaultLayout().withModule(id,new RpgHudLayout.ModuleConfig(0,0,scale,.6f,true))
                .withShopCenter(id,size[0],size[1],edge,edge);
            float[] r=new float[4];geometry(layout,id,size[0],size[1],r);
            assertTrue(r[0]>=0 && r[1]>=0 && r[0]+r[2]<=size[0]+.01 && r[1]+r[3]<=size[1]+.01);
            assertEquals(.6f,RpgHudLayout.read(layout.toJson()).module(id).alpha);
        }
    }
    @Test void olderLayoutsGetShopDefaultsWithoutResettingNpcPosition() {
        RpgHudLayout l=RpgHudLayout.read("{\"modules\":{\"npc\":{\"dx\":0.1,\"dy\":-0.1}},\"commands\":[]}");
        assertEquals(.1f,l.module(RpgHudLayout.MOD_NPC).dx);
        assertEquals(0,l.module(RpgHudLayout.MOD_SHOP).dx);
        assertEquals(1,l.module(RpgHudLayout.MOD_SHOP).scale);
    }
    private static void geometry(RpgHudLayout l,String id,float w,float h,float[] r) {
        if(id.equals(RpgHudLayout.MOD_NPC))l.npcGeometry(w,h,r);else l.shopGeometry(w,h,r);
    }
}
