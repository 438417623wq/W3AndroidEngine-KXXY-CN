package com.etheller.warsmash.viewer5;

import com.badlogic.gdx.math.Matrix4;

/**
 * The depth map of the models that cast shadows, as the models of a scene read it to be darkened where another model
 * stands between them and the light. A scene without one draws its models unshadowed.
 */
public final class ShadowReceiver {
	/** The GL depth texture; the nearer to the light a surface is, the smaller its depth. */
	public int texture;
	/** The side of the map, in texels. */
	public int size;
	/** From the world to the map: the position on its plane in x and y, and the depth, each from 0 to 1. */
	public final Matrix4 worldToMap = new Matrix4();
	/** How much light a fully shadowed surface loses, from 0 to 1. */
	public float strength;
	/** How much nearer the light than the map's depth a surface is still taken to be lit, in depth. */
	public float depthBias;
	/** How far a surface is moved along its normal before it is looked up, in world units. */
	public float normalBias;
	/** Changes with every frame the values above are set, so that a program takes them once. */
	public int stamp;
}
