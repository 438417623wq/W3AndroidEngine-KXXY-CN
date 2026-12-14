package com.etheller.warsmash.viewer5.handlers.mdx;

final class TextureIds {
	private TextureIds() {
	}

	/**
	 * Model data may name no texture (-1) or one past the texture list. Both draw
	 * with the first texture, as layers always have; fixing it once at load keeps
	 * the render paths free of range checks.
	 */
	static int valid(final long id, final int textureCount) {
		return ((id >= 0) && (id < textureCount)) ? (int) id : 0;
	}
}
