package com.etheller.warsmash.viewer5;

/**
 * The terrain fog styles in the order of the map information file (0 is no fog). The last three come with the
 * Reforged maps: a height fog around the camera, and the exponential fogs over the linear distance ramp instead of the
 * whole depth.
 */
public enum FogStyle {
	NONE, LINEAR, EXPONENTIAL_1, EXPONENTIAL_2, HEIGHT, RAMPED_EXPONENTIAL_1, RAMPED_EXPONENTIAL_2;
}
