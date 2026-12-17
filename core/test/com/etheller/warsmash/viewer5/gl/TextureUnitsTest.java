package com.etheller.warsmash.viewer5.gl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.GL20;
import com.etheller.warsmash.viewer5.handlers.mdx.MdxShaders;

class TextureUnitsTest {
	private static final int LIGHTS_UNIT = 14;
	private static final int ENVIRONMENT_UNIT = 5;

	/** Keeps the texture bound on each unit, as a driver does. */
	private static final class Units {
		int active = GL20.GL_TEXTURE0;
		int nextName = 1;
		final Map<Integer, Integer> bound = new HashMap<>();
		Buffer lastImage;
		boolean imageCalled;

		int on(final int unit) {
			return this.bound.getOrDefault(GL20.GL_TEXTURE0 + unit, 0);
		}

		GL20 gl() {
			return (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
					(proxy, method, args) -> {
						switch (method.getName()) {
						case "glGenTexture":
							return this.nextName++;
						case "glActiveTexture":
							this.active = (Integer) args[0];
							return null;
						case "glBindTexture":
							this.bound.put(this.active, (Integer) args[1]);
							return null;
						case "glGetIntegerv":
							if ((Integer) args[0] == GL20.GL_ACTIVE_TEXTURE) {
								((IntBuffer) args[1]).put(0, this.active);
							}
							return null;
						case "glTexImage2D":
							this.imageCalled = true;
							this.lastImage = (Buffer) args[8];
							return null;
						default:
							return null;
						}
					});
		}
	}

	@Test
	void anUnguardedBindInTheMiddleOfADrawReplacesTheLights() {
		final Units units = new Units();
		final GL20 gl = units.gl();
		final DataTexture lights = new DataTexture(gl, 4, 4, 2);
		lights.bind(LIGHTS_UNIT);
		final int environment = gl.glGenTexture();

		// what libGDX's Texture.bind() did when the environment map changed its step
		gl.glBindTexture(GL20.GL_TEXTURE_2D, environment);

		assertEquals(environment, units.on(LIGHTS_UNIT));
	}

	@Test
	void theEnvironmentMapIsFilledOnItsOwnUnitAndTheActiveUnitComesBack() {
		final Units units = new Units();
		final GL20 gl = units.gl();
		final DataTexture lights = new DataTexture(gl, 4, 4, 2);
		lights.bind(LIGHTS_UNIT);
		final int environment = gl.glGenTexture();

		TextureUnits.onUnit(gl, ENVIRONMENT_UNIT, () -> gl.glBindTexture(GL20.GL_TEXTURE_2D, environment));

		assertEquals(lights.texture, units.on(LIGHTS_UNIT));
		assertEquals(environment, units.on(ENVIRONMENT_UNIT));
		assertEquals(GL20.GL_TEXTURE0 + LIGHTS_UNIT, units.active);
	}

	@Test
	void theRowsNoUploadReachedAreZero() {
		final Units units = new Units();
		final DataTexture lights = new DataTexture(units.gl(), 4, 4, 1);
		lights.reserve(4, 8);

		assertTrue(units.imageCalled);
		assertNotNull(units.lastImage, "a texture made without data holds what the driver's memory held");
		final FloatBuffer texels = (FloatBuffer) units.lastImage;
		assertEquals(4 * 8 * 4, texels.remaining());
		for (int i = 0; i < texels.remaining(); i++) {
			assertEquals(0f, texels.get(i));
		}
	}

	@Test
	void theHdShadersLightOnlyTheLightsInUse() {
		final String vertex = MdxShaders.vsHd;
		final String fragment = MdxShaders.fsHd(false, false, true);
		final Pattern byHeight = Pattern.compile("u_lightTextureHeight\\s*>");
		assertTrue(!byHeight.matcher(vertex).find() && !byHeight.matcher(fragment).find(),
				"rows past the lights in use hold the lights of earlier models");
		assertTrue(vertex.contains("uniform float u_lightCount;"));
		assertTrue(fragment.contains("uniform float u_lightCount;"));
		assertTrue(Pattern.compile("u_lightCount > 7\\.5").matcher(vertex).find());
		assertTrue(Pattern.compile("u_lightCount > 7\\.5").matcher(fragment).find());
	}
}
