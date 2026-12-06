package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.parsers.fdf.frames.UIFrame;
import com.etheller.warsmash.testing.TestObjects;
import com.etheller.warsmash.viewer5.handlers.w3x.War3MapViewer;

class MobaControlAdapterTest {
    @Test
    void controlsAreCreatedOnEntryAndReleasedOnExitWithoutDrawing() {
        final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
        TestObjects.set(ui, "war3MapViewer", TestObjects.allocate(War3MapViewer.class));
        final MobaControlAdapter adapter = new MobaControlAdapter(ui);
        adapter.changeScheme(ControlScheme.RTS);
        assertNull(ui.mobile);
        assertNull(ui.moba);
        // Close resets the adapter, as happens when its screen is disposed.
        adapter.close();
        adapter.changeScheme(ControlScheme.MOBA);
        final MeleeUIMobile first = ui.mobile;
        assertNotNull(first);
        assertNotNull(ui.moba);
        assertNotNull(TestObjects.get(ui.war3MapViewer, "beforeRenderHook"));
        adapter.changeScheme(ControlScheme.MOBA);
        assertSame(first, ui.mobile, "Repeated notifications must not allocate another controller");
        adapter.close();
        assertNull(ui.mobile);
        assertNull(ui.moba);
        assertNull(TestObjects.get(ui.war3MapViewer, "beforeRenderHook"));
        adapter.close();
        adapter.changeScheme(ControlScheme.MOBA);
        assertNotSame(first, ui.mobile, "Disposed controllers must not be reused");
        adapter.close();
    }

    @Test
    void cinematicsAndModalFramesPreventMobaInput() {
        final MeleeUI ui = TestObjects.allocate(MeleeUI.class);
        TestObjects.set(ui, "scriptDialogs", new ArrayList<>());
        ui.userControlEnabled = true;
        ui.userUIEnabled = true;
        assertTrue(MobaControlAdapter.inputAllowed(ui));
        ui.userControlEnabled = false;
        assertFalse(MobaControlAdapter.inputAllowed(ui));
        ui.userControlEnabled = true;
        ui.userUIEnabled = false;
        assertFalse(MobaControlAdapter.inputAllowed(ui));
        ui.userUIEnabled = true;
        final UIFrame modal = new com.etheller.warsmash.parsers.fdf.frames.SimpleFrame("modal", null);
        modal.setVisible(true);
        TestObjects.set(ui, "modalFrames", new UIFrame[] { modal });
        assertFalse(MobaControlAdapter.inputAllowed(ui));
    }
}
