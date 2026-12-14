package com.etheller.warsmash.viewer5.handlers.mdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import com.hiveworkshop.rms.parsers.mdlx.MdlxLayer;
import com.hiveworkshop.rms.parsers.mdlx.MdlxParticleEmitter2;

class TextureIdsTest {
	@Test
	void layerWithNoTextureUsesFirstTexture() {
		final MdlxLayer layer = new MdlxLayer();
		layer.setTextureId(-1);
		assertEquals(0, TextureIds.valid(layer.getTextureId(), 3));
	}

	@Test
	void layerPastTextureListUsesFirstTexture() {
		final MdlxLayer layer = new MdlxLayer();
		layer.setTextureId(7);
		assertEquals(0, TextureIds.valid(layer.getTextureId(), 3));
	}

	@Test
	void emitterWithBadTextureUsesFirstTexture() {
		final MdlxParticleEmitter2 emitter = new MdlxParticleEmitter2();
		emitter.setTextureId(-1);
		assertEquals(0, TextureIds.valid(emitter.getTextureId(), 2));
		emitter.setTextureId(2);
		assertEquals(0, TextureIds.valid(emitter.getTextureId(), 2));
	}

	@Test
	void validIdsAreKept() {
		assertEquals(2, TextureIds.valid(2, 3));
		assertEquals(0, TextureIds.valid(0, 1));
		assertEquals(0, TextureIds.valid(4294967295L, 3));
	}
}
