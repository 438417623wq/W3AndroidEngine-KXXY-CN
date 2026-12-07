package com.etheller.warsmash.viewer5.handlers.mdx;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.etheller.warsmash.util.PerfStats;
import com.etheller.warsmash.viewer5.Model;
import com.etheller.warsmash.viewer5.ModelViewer;
import com.etheller.warsmash.viewer5.Scene;
import com.etheller.warsmash.viewer5.SkeletalNode;
import com.etheller.warsmash.viewer5.gl.ANGLEInstancedArrays;
import com.etheller.warsmash.viewer5.gl.DrawState;
import com.etheller.warsmash.viewer5.handlers.w3x.DynamicShadowManager;

public class EmitterGroup extends GenericGroup {
	/**
	 * While a scene draws its models the divisors of the particle attributes stay set from one emitter group to the
	 * next, as the groups of the instances in a row mostly follow one another; whatever draws other things in the
	 * meantime ends the session first.
	 */
	private static EmitterLocations sessionLocations;
	private static ANGLEInstancedArrays sessionArrays;

	private final MdxModel model;

	public EmitterGroup(final MdxModel model) {
		this.model = model;
	}

	@Override
	public void render(final MdxComplexInstance instance, final Matrix4 mvp) {
		if (DynamicShadowManager.IS_SHADOW_MAPPING) {
			return;
		}

		final Scene scene = instance.scene;
		final SkeletalNode[] nodes = instance.nodes;
		final Model<?> model = instance.model;
		final ModelViewer viewer = model.viewer;
		final GL20 gl = viewer.gl;
		final ANGLEInstancedArrays instancedArrays = viewer.webGL.instancedArrays;
		final ShaderProgram shader = ((MdxModel) model).handler.shaders.particles;

		DrawState.depthMask(gl, false);
		DrawState.blend(gl, true);
		DrawState.cullFace(gl, false);
		DrawState.depthTest(gl, true);

		// Most of the time an emitter has no particle alive, and the setup of the program and its attributes below
		// is many calls into the driver.
		if (!GeometryEmitterFuncs.anyToDraw(nodes, getObjectArray())) {
			return;
		}

		viewer.webGL.useShaderProgram(shader);

		final EmitterLocations loc = EmitterLocations.of(shader);
		shader.setUniformMatrix(loc.mvp, mvp);
		shader.setUniformi(loc.texture, 0);

		if (sessionLocations != loc) {
			endSession();
			final int a_position = loc.position;
			instancedArrays.glVertexAttribDivisorANGLE(a_position, 0);

			gl.glBindBuffer(GL20.GL_ARRAY_BUFFER, viewer.rectBuffer);
			gl.glVertexAttribPointer(a_position, 1, GL20.GL_UNSIGNED_BYTE, false, 0, 0);

			setDivisors(instancedArrays, loc, 1);
			if (DrawState.isTracking()) {
				sessionLocations = loc;
				sessionArrays = instancedArrays;
			}
		}

		if (GeometryEmitterFuncs.renderEmitters(nodes, getObjectArray(), shader, loc) > 0) {
			PerfStats.count(PerfStats.Count.EMITTER_GROUPS_DRAWN, 1);
		}

		if (sessionLocations != loc) {
			setDivisors(instancedArrays, loc, 0);
		}
	}

	private static void setDivisors(final ANGLEInstancedArrays instancedArrays, final EmitterLocations loc,
			final int divisor) {
		instancedArrays.glVertexAttribDivisorANGLE(loc.p0, divisor);
		instancedArrays.glVertexAttribDivisorANGLE(loc.p1, divisor);
		instancedArrays.glVertexAttribDivisorANGLE(loc.p2, divisor);
		instancedArrays.glVertexAttribDivisorANGLE(loc.p3, divisor);
		instancedArrays.glVertexAttribDivisorANGLE(loc.health, divisor);
		instancedArrays.glVertexAttribDivisorANGLE(loc.color, divisor);
		instancedArrays.glVertexAttribDivisorANGLE(loc.tail, divisor);
		instancedArrays.glVertexAttribDivisorANGLE(loc.leftRightTop, divisor);
	}

	/** Puts the divisors of the particle attributes back, before anything else draws. */
	public static void endSession() {
		if (sessionLocations != null) {
			final EmitterLocations loc = sessionLocations;
			sessionLocations = null;
			setDivisors(sessionArrays, loc, 0);
		}
	}
}
