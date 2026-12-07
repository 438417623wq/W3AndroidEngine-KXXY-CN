package com.etheller.warsmash.viewer5.handlers.w3x.ui;

import com.etheller.warsmash.parsers.fdf.GameUI;
import com.etheller.warsmash.parsers.fdf.datamodel.FrameClass;
import com.etheller.warsmash.parsers.fdf.datamodel.FrameDefinition;
import com.etheller.warsmash.parsers.fdf.datamodel.fields.FloatFrameDefinitionField;
import com.etheller.warsmash.parsers.fdf.datamodel.fields.StringFrameDefinitionField;
import com.etheller.warsmash.parsers.fdf.frames.BackdropFrame;
import com.etheller.warsmash.parsers.fdf.frames.GlueTextButtonFrame;
import com.etheller.warsmash.parsers.fdf.frames.UIFrame;

/**
 * Buttons of the game menu's own look made by code. The text is a frame of its own that the button names, which a
 * button made from the bare template does not have.
 */
final class MenuButtons {
	private MenuButtons() {
	}

	/**
	 * @return an enabled button of the menu's look, not yet placed or added to its parent; null when the data lacks the
	 *         menu's templates
	 */
	static GlueTextButtonFrame make(final GameUI rootFrame, final String name, final String label, final UIFrame parent,
			final float width, final float height) {
		return make(rootFrame, name, label, parent, width, height, false);
	}

	/**
	 * @param solid whether the button must hide what is behind it: the menu's panel does that for its buttons, but a
	 *              button on the bare game view needs a backing where the skin's background is not opaque
	 */
	static GlueTextButtonFrame make(final GameUI rootFrame, final String name, final String label, final UIFrame parent,
			final float width, final float height, final boolean solid) {
		final FrameDefinition buttonTemplate = rootFrame.getTemplates().getFrame("EscMenuButtonTemplate");
		final FrameDefinition textTemplate = rootFrame.getTemplates().getFrame("EscMenuButtonTextTemplate");
		if ((buttonTemplate == null) || (textTemplate == null)) {
			return null;
		}
		final FrameDefinition text = new FrameDefinition(FrameClass.Frame, "TEXT", name + "Text");
		text.inheritFrom(textTemplate, false);
		text.set("Text", new StringFrameDefinitionField(label));
		final FrameDefinition button = new FrameDefinition(FrameClass.Frame, "GLUETEXTBUTTON", name);
		button.inheritFrom(buttonTemplate, true);
		button.set("ButtonText", new StringFrameDefinitionField(name + "Text"));
		button.set("Width", new FloatFrameDefinitionField(width));
		button.set("Height", new FloatFrameDefinitionField(height));
		button.add(text);
		final UIFrame made = rootFrame.inflate(button, parent, null, true);
		if (!(made instanceof GlueTextButtonFrame)) {
			return null;
		}
		final GlueTextButtonFrame buttonFrame = (GlueTextButtonFrame) made;
		buttonFrame.setEnabled(true);
		if (solid) {
			back(rootFrame, buttonFrame.getControlBackdrop());
			back(rootFrame, buttonFrame.getControlPushedBackdrop());
			back(rootFrame, buttonFrame.getControlDisabledBackdrop());
		}
		return buttonFrame;
	}

	/** Mean opacity from which a skin's background hides what is behind it. */
	static final float SOLID = 0.99f;

	private static void back(final GameUI rootFrame, final UIFrame backdrop) {
		if ((backdrop instanceof BackdropFrame) && (((BackdropFrame) backdrop).getBackground() != null)) {
			((BackdropFrame) backdrop).setOpaqueBacking(
					!isSolid(rootFrame.textureOpacity(((BackdropFrame) backdrop).getBackground())));
		}
	}

	/** Whether a background of this mean opacity needs no backing under it. */
	static boolean isSolid(final float meanOpacity) {
		return meanOpacity >= SOLID;
	}
}
