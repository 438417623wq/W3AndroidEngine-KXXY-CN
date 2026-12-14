package com.etheller.warsmash.viewer5.handlers.w3x.simulation.data;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashMap;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.StringBundle;

class CUnitDataHeaderTest {
    private CUnitData data() throws Exception {
        CUnitData data = TestObjects.allocate(CUnitData.class);
        DataTable table = new DataTable(StringBundle.EMPTY);
        table.put("unitAbilID", new Element("unitAbilID", table));
        table.put("unitWeapID", new Element("unitWeapID", table));
        TestObjects.set(data, "unitData", table);
        TestObjects.set(data, "unitIdToUnitTypeLightweight", new HashMap<>());
        TestObjects.set(data, "lightweightScannedKeyCount", -1);
        return data;
    }
    @Test void slicedPreloadSkipsColumnHeaders() throws Exception {
        CUnitData data = data();
        assertTrue(data.scanUnitTypesLightweightFor(1_000_000_000L));
        assertTrue(data.getAllUnitTypesLightweight().isEmpty());
    }
    @Test void fullPreloadSkipsColumnHeaders() throws Exception {
        assertTrue(data().getAllUnitTypesLightweight().isEmpty());
    }
}
