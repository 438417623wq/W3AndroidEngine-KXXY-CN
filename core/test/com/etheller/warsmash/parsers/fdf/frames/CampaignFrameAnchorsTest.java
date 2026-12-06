package com.etheller.warsmash.parsers.fdf.frames;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
import com.etheller.warsmash.parsers.fdf.datamodel.FramePoint;

class CampaignFrameAnchorsTest {
    private SimpleFrame screen() {
        final SimpleFrame root = new SimpleFrame("screen", null);
        root.getRenderBounds().set(0, 0, 0.8f, 0.6f);
        return root;
    }

    private void scriptPoint(final SimpleFrame frame, final SimpleFrame root,
            final FramePoint point, final float x, final float y) {
        frame.clearFillParentPoints();
        frame.addSetPoint(new SetPoint(point, root, FramePoint.BOTTOMLEFT, x, y));
        frame.anchorsDecideSize();
    }

    private void assertMask(final float left, final float right) {
        final SimpleFrame root = screen();
        final SimpleFrame mask = new SimpleFrame("FullScreenHelperDE", root);
        mask.setSetAllPoints(true);
        scriptPoint(mask, root, FramePoint.BOTTOMLEFT, left, 0);
        scriptPoint(mask, root, FramePoint.TOPRIGHT, right, 0.6f);
        mask.positionBounds(null, null);
        assertEquals(left, mask.getRenderBounds().x, 0.00001f);
        assertEquals(right - left, mask.getRenderBounds().width, 0.00001f);
        assertEquals(0, mask.getRenderBounds().y, 0.00001f);
        assertEquals(0.6f, mask.getRenderBounds().height, 0.00001f);
    }

    @Test void leftCinematicPillarStaysOutsideTheScene() { assertMask(-0.5f, 0); }
    @Test void rightCinematicPillarStaysOutsideTheScene() { assertMask(0.8f, 1.5f); }
    @Test void fadeStillCoversTheFullScreen() { assertMask(-0.5f, 1.5f); }

    @Test void unpositionedTemplateStillFillsItsParent() {
        final SimpleFrame root = screen();
        final SimpleFrame frame = new SimpleFrame("fill", root);
        frame.setSetAllPoints(true);
        frame.positionBounds(null, null);
        assertEquals(root.getRenderBounds(), frame.getRenderBounds());
    }

    @Test void explicitTemplatePointSurvivesDefaultRemoval() {
        final SimpleFrame root = screen();
        final SimpleFrame frame = new SimpleFrame("anchored", root);
        frame.setSetAllPoints(true);
        frame.addSetPoint(new SetPoint(FramePoint.BOTTOMLEFT, root, FramePoint.BOTTOMLEFT, 0.1f, 0.2f));
        scriptPoint(frame, root, FramePoint.TOPRIGHT, 0.5f, 0.6f);
        frame.positionBounds(null, null);
        assertEquals(0.1f, frame.getRenderBounds().x, 0.00001f);
        assertEquals(0.2f, frame.getRenderBounds().y, 0.00001f);
        assertEquals(0.4f, frame.getRenderBounds().width, 0.00001f);
        assertEquals(0.4f, frame.getRenderBounds().height, 0.00001f);
    }
}
