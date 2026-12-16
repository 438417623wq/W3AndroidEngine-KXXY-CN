package com.etheller.warsmash.viewer5;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector3;
import com.etheller.warsmash.units.Element;

public class FogSettings {
	/** The first map information format with the Reforged fog fields and styles. */
	public static final int REFORGED_MAP_FORMAT = 39;

	public FogStyle style = FogStyle.NONE;
	public Color color = Color.BLACK;
	/**
	 * The exponential coefficient per world unit of depth, as a map, a fog native or the interface data give it (the
	 * game applies it unscaled). The two ramped styles multiply it with their 0 to 1 distance ramp instead.
	 */
	public float density;
	public float start;
	public float end;
	/** Largest share of the fog colour that fog may reach (w3i v39+); 1 is the classic unlimited fog. */
	public float maxOpacity = 1f;
	/**
	 * Height fog of the height style: full fog at and below heightMin (the map's Height Start), none at and above
	 * heightMax (Height End).
	 */
	public float heightMin;
	public float heightMax;
	/** w3i v39+: draw the fog over the sky too (the sky scene then uses the world fog). */
	public boolean drawOverSky;
	/**
	 * The Reforged graphics fog by the square of the classic amount, with the opacity cap squared as well, so the fog
	 * thickens slowly from the near distance instead of linearly.
	 */
	public boolean squaredFalloff;
	/**
	 * Where the height style measures its distance from and the lowest height its fog reaches: the eye of the scene's
	 * camera.
	 */
	public Vector3 origin;

	public void copyFrom(final FogSettings other) {
		this.color = other.color;
		this.style = other.style;
		this.density = other.density;
		this.start = other.start;
		this.end = other.end;
		this.maxOpacity = other.maxOpacity;
		this.heightMin = other.heightMin;
		this.heightMax = other.heightMax;
		this.drawOverSky = other.drawOverSky;
		this.squaredFalloff = other.squaredFalloff;
	}

	/**
	 * The linear start and end of a Reforged map or native, used over the z range when set: the fog has one distance
	 * range, which the styles without a ramp leave unused. The unset value is the same start and end (10000 twice).
	 */
	public void takeLinearRange(final float linearStart, final float linearEnd) {
		if ((linearEnd > linearStart) && (linearEnd > 0)) {
			this.start = linearStart;
			this.end = linearEnd;
		}
	}

	/** The fog alpha is not a colour for the shaders; they read it as the opacity cap. */
	public void uploadUniforms(final ShaderProgram shader) {
		shader.setUniformf("u_fogColor", this.color.r, this.color.g, this.color.b, this.maxOpacity);
		shader.setUniformf("u_fogParams", this.style.ordinal(), this.start, this.end, this.density);
		shader.setUniformf("u_fogHeight", this.drawOverSky ? 1f : 0f, this.heightMin, this.heightMax,
				this.squaredFalloff ? 1f : 0f);
		if ((this.style == FogStyle.HEIGHT) && (this.origin != null)) {
			shader.setUniformf("u_fogOrigin", this.origin.x, this.origin.y, this.origin.z);
		}
	}

	/** The same with the locations of u_fogColor, u_fogParams, u_fogHeight and u_fogOrigin already found. */
	public void uploadUniforms(final ShaderProgram shader, final int colorLocation, final int paramsLocation,
			final int heightLocation, final int originLocation) {
		shader.setUniformf(colorLocation, this.color.r, this.color.g, this.color.b, this.maxOpacity);
		shader.setUniformf(paramsLocation, this.style.ordinal(), this.start, this.end, this.density);
		shader.setUniformf(heightLocation, this.drawOverSky ? 1f : 0f, this.heightMin, this.heightMax,
				this.squaredFalloff ? 1f : 0f);
		if ((this.style == FogStyle.HEIGHT) && (this.origin != null)) {
			shader.setUniformf(originLocation, this.origin.x, this.origin.y, this.origin.z);
		}
	}

	/**
	 * What a glue or model scene takes from a fog description: the style, colour and range, with the Reforged graphics
	 * fogging by the square of the amount in these scenes as in the world.
	 */
	public void takeSceneFog(final FogSettings fog, final boolean squared) {
		this.style = fog.style;
		this.color = fog.color;
		this.density = fog.density;
		this.start = fog.start;
		this.end = fog.end;
		this.squaredFalloff = squared;
	}

	public void setStyleByIndex(final int styleValue) {
		this.style = ((styleValue >= 0) && (styleValue < FogStyle.values().length)) ? FogStyle.values()[styleValue]
				: FogStyle.NONE;
	}

	@Override
	public String toString() {
		return "FogSettings [style=" + this.style + ", color=" + this.color + ", density=" + this.density + ", start="
				+ this.start + ", end=" + this.end + "]";
	}

	/**
	 * The terrain fog of a map information file, or null where the game does not take it from there. Older maps set
	 * their fog from the map script (the editor writes it into the script's main function), and the game leaves these
	 * fields alone; the Reforged format has styles and fields no script call of the old game sets.
	 *
	 * @param storedColor the four colour bytes as stored: blue, green, red, alpha
	 */
	public static FogSettings ofMapInformation(final int format, final int style, final float[] zRange,
			final float density, final short[] storedColor, final float[] heightRange, final float[] linearRange,
			final float maxOpacity, final boolean drawOverSky) {
		if ((format < REFORGED_MAP_FORMAT) || (style <= 0) || (style >= FogStyle.values().length)) {
			return null;
		}
		final FogSettings fog = new FogSettings();
		fog.setStyleByIndex(style);
		fog.start = zRange[0];
		fog.end = zRange[1];
		fog.takeLinearRange(linearRange[0], linearRange[1]);
		fog.maxOpacity = ((maxOpacity > 0) && (maxOpacity < 1)) ? maxOpacity : 1f;
		fog.heightMin = heightRange[0];
		fog.heightMax = heightRange[1];
		fog.drawOverSky = drawOverSky;
		fog.density = density;
		fog.color = new Color((storedColor[2] & 0xFF) / 255f, (storedColor[1] & 0xFF) / 255f,
				(storedColor[0] & 0xFF) / 255f, 1f);
		return fog;
	}

	public static FogSettings parse(final Element zFogElement, final int gameVersionIndex) {
		final FogSettings newFogSettings = new FogSettings();
		// Some entries (DefaultZFog) list one value for every game version; past its end every field reads 0, which
		// is linear black fog ending at the camera and blacks out the whole world after ResetTerrainFog.
		final List<String> styles = zFogElement.getFieldAsList("Style");
		final int index = styles == null ? gameVersionIndex
				: Math.max(0, Math.min(gameVersionIndex, styles.size() - 1));
		final int styleValue = zFogElement.getFieldAsInteger("Style", index) + 1;
		newFogSettings.setStyleByIndex(styleValue);
		newFogSettings.start = zFogElement.getFieldAsFloat("Start", index);
		newFogSettings.end = zFogElement.getFieldAsFloat("End", index);
		newFogSettings.density = zFogElement.getFieldAsFloat("Density", index);
		final float a = zFogElement.getFieldAsFloat("Color", index * 4) / 255f;
		final float r = zFogElement.getFieldAsFloat("Color", 1 + (index * 4)) / 255f;
		final float g = zFogElement.getFieldAsFloat("Color", 2 + (index * 4)) / 255f;
		final float b = zFogElement.getFieldAsFloat("Color", 3 + (index * 4)) / 255f;
		newFogSettings.color = new Color(r, g, b, a);
		return newFogSettings;
	}
}
