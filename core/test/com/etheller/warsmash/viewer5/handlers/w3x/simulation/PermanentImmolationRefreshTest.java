package com.etheller.warsmash.viewer5.handlers.w3x.simulation;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.util.*;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.util.War3ID;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.CAbility;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.neutral.creeps.CAbilityPermanentImmolation;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.abilities.skills.util.CBuffTimed;
import com.etheller.warsmash.viewer5.handlers.w3x.simulation.util.*;

class PermanentImmolationRefreshTest {
    private void verify(float before, float after) {
        CSimulation game = TestObjects.allocate(CSimulation.class);
        TestObjects.set(game,"timerFiringExactTime",Double.NaN);
        TestObjects.set(game,"handleIdAllocator",new HandleIdAllocator());
        TestObjects.set(game,"handleIdToAbility",new HashMap<>());
        TestObjects.set(game,"simulationRenderController",Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{SimulationRenderController.class},(proxy,method,args) -> SimulationRenderComponentModel.DO_NOTHING));
        CUnit unit = TestObjects.allocate(CUnit.class);
        List<CAbility> abilities = new ArrayList<>();
        TestObjects.set(unit,"abilities",abilities);
        TestObjects.set(unit,"stateNotifier",new CUnitStateListener.CUnitStateNotifier());
        CAbilityPermanentImmolation source = new CAbilityPermanentImmolation(2,War3ID.fromString("Aclf"),true);
        TestObjects.set(source,"buffId",War3ID.fromString("Bclf"));
        TestObjects.set(source,"duration",before);
        Class<?>[] signature = {CSimulation.class,CUnit.class};
        TestObjects.call(source,"markTarget",signature,game,unit);
        CBuffTimed first = (CBuffTimed)abilities.get(0);
        TestObjects.set(source,"duration",after);
        TestObjects.call(source,"markTarget",signature,game,unit);
        assertEquals(1,abilities.size());
        CBuffTimed current = (CBuffTimed)abilities.get(0);
        assertEquals(after,current.getDurationMax());
        assertEquals(after,current.getDurationRemaining(game,unit),0.0001);
        if(before==after) assertSame(first,current); else assertNotSame(first,current);
        current.setTimerPaused(true); current.onTick(game,unit);
        assertTrue(current.getDurationRemaining(game,unit)>=after);
        current.onDeath(game,unit); assertTrue(abilities.isEmpty());
        TestObjects.call(source,"markTarget",signature,game,unit);
        assertEquals(after,((CBuffTimed)abilities.get(0)).getDurationMax());
    }
    @Test void longerDurationReplacesOldMark() { verify(1,5); }
    @Test void shorterDurationReplacesOldMark() { verify(5,1); }
    @Test void equalDurationReusesMark() { verify(5,5); }
}
