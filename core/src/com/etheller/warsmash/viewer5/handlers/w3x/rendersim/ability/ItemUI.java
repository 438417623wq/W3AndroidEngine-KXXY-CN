package com.etheller.warsmash.viewer5.handlers.w3x.rendersim.ability;

public class ItemUI {
	private final IconUI iconUI;
	private volatile String name;
	private volatile String description;
	private volatile String itemIconPathForDragging;

	public ItemUI(final IconUI iconUI, final String name, final String description,
			final String itemIconPathForDragging) {
		this.iconUI = iconUI;
		this.name = name;
		this.description = description;
		this.itemIconPathForDragging = itemIconPathForDragging;
	}

	public IconUI getIconUI() {
		return this.iconUI;
	}

	public String getName() {
		return this.name;
	}

	public String getDescription() {
		return this.description;
	}

	public String getItemIconPathForDragging() {
		return this.itemIconPathForDragging;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public void setDescription(final String description) {
		this.description = description;
	}

	public void setItemIconPathForDragging(final String itemIconPathForDragging) {
		this.itemIconPathForDragging = itemIconPathForDragging;
	}
}
