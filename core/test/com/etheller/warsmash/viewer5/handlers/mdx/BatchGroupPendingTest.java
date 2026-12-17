package com.etheller.warsmash.viewer5.handlers.mdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.lang.reflect.Proxy;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.GL20;
import com.etheller.warsmash.viewer5.Texture;

class BatchGroupPendingTest {
	private static final int BONES_UNIT = 15;
	/** The active texture unit, as the driver keeps it. */
	private int active = GL20.GL_TEXTURE0 + BONES_UNIT;
	private int activeWhenAsked = -1;
	private final GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
			(proxy, method, args) -> {
				if (method.getName().equals("glActiveTexture")) {
					this.active = (Integer) args[0];
				}
				return null;
			});

	/** A texture let go without a stand-in: pending until something asks for it, then read again with or without a stand-in. */
	private final class LetGo extends Texture {
		private final boolean standIn;
		int asked;

		LetGo(final boolean standIn) {
			super(null, ".dds", null, "x.dds", null);
			this.standIn = standIn;
			setPending(true);
		}

		@Override
		public void markDrawn() {
			BatchGroupPendingTest.this.activeWhenAsked = BatchGroupPendingTest.this.active;
			this.asked++;
			if (this.standIn) {
				setPending(false);
			}
		}

		@Override
		public void bind(final int unit) {
		}

		@Override
		public void internalBind() {
		}

		@Override
		public int getWidth() {
			return 0;
		}

		@Override
		public int getHeight() {
			return 0;
		}

		@Override
		public int getGlTarget() {
			return 0;
		}

		@Override
		public int getGlHandle() {
			return 0;
		}

		@Override
		public void setWrapS(final boolean wrapS) {
		}

		@Override
		public void setWrapT(final boolean wrapT) {
		}

		@Override
		protected void lateLoad() {
		}

		@Override
		protected void load(final InputStream src, final Object options) {
		}

		@Override
		protected void error(final Exception e) {
		}
	}

	@Test
	void aSkippedDrawStillAsksForATextureThatWasLetGo() {
		final LetGo texture = new LetGo(false);
		assertTrue(BatchGroup.isPending(this.gl, texture));
		assertEquals(1, texture.asked);
	}

	@Test
	void aTextureReadAtOnceBindsItselfOnTheDiffuseUnitNotOnTheBones() {
		final LetGo texture = new LetGo(false);
		BatchGroup.isPending(this.gl, texture);
		assertEquals(GL20.GL_TEXTURE0, this.activeWhenAsked);
	}

	@Test
	void aTextureWithAStandInIsDrawnAtOnce() {
		final LetGo texture = new LetGo(true);
		assertFalse(BatchGroup.isPending(this.gl, texture));
		assertEquals(1, texture.asked);
	}

	@Test
	void aReadyTextureIsNotAskedFor() {
		final LetGo texture = new LetGo(true);
		texture.markDrawn();
		texture.asked = 0;
		assertFalse(BatchGroup.isPending(this.gl, texture));
		assertEquals(0, texture.asked);
		assertFalse(BatchGroup.isPending(this.gl, null));
	}
}
