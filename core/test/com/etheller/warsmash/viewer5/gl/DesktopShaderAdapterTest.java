package com.etheller.warsmash.viewer5.gl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.glutils.ShaderProgram;

class DesktopShaderAdapterTest {
	@Test
	void versionDirectiveIsRemovedButTheShaderBodyStays() {
		assertEquals("void main() {}\n",
				DesktopShaderAdapter.stripVersionDirective("#version 120\r\nvoid main() {}\n"));
		assertEquals("void main() {}\n",
				DesktopShaderAdapter.stripVersionDirective("#version 330 core\nvoid main() {}\n"));
	}

	@Test
	void sourceWithoutVersionDirectiveIsUnchanged() {
		final String source = "varying vec4 v_color;\n";
		assertEquals(source, DesktopShaderAdapter.stripVersionDirective(source));
	}

	@Test
	void prependsDeclareTheCoreProfileCompatibilityMacros() {
		assertTrue(DesktopShaderAdapter.VERTEX_PREPEND.startsWith("#version 330 core\n"));
		assertTrue(DesktopShaderAdapter.VERTEX_PREPEND.contains("#define attribute in\n"));
		assertTrue(DesktopShaderAdapter.VERTEX_PREPEND.contains("#define varying out\n"));

		assertTrue(DesktopShaderAdapter.FRAGMENT_PREPEND.startsWith("#version 330 core\n"));
		assertTrue(DesktopShaderAdapter.FRAGMENT_PREPEND.contains("#define varying in\n"));
		assertTrue(DesktopShaderAdapter.FRAGMENT_PREPEND.contains("out vec4 g_fragColor;\n"));
		assertTrue(DesktopShaderAdapter.FRAGMENT_PREPEND.contains("#define gl_FragColor g_fragColor\n"));
	}

	@Test
	void coreProfileSourcesAreRecognised() {
		assertTrue(DesktopShaderAdapter.declaresCoreVersion("#version 330 core\r\nvoid main() {}\n"));
		assertTrue(DesktopShaderAdapter.declaresCoreVersion("\n  #version 410 core\nvoid main() {}\n"));
		assertFalse(DesktopShaderAdapter.declaresCoreVersion("#version 120\nvoid main() {}\n"));
		assertFalse(DesktopShaderAdapter.declaresCoreVersion("attribute vec4 a;\nvoid main() {}\n"));
		assertFalse(DesktopShaderAdapter.declaresCoreVersion(null));
	}

	@Test
	void coreProfileStagesAreCompiledWithoutThePrependAndItIsRestored() {
		final String vertex = ShaderProgram.prependVertexCode;
		final String fragment = ShaderProgram.prependFragmentCode;
		try {
			ShaderProgram.prependVertexCode = "V";
			ShaderProgram.prependFragmentCode = "F";
			assertEquals("|F", DesktopShaderAdapter.compileWithout(true, false,
					() -> ShaderProgram.prependVertexCode + "|" + ShaderProgram.prependFragmentCode));
			assertEquals("V|", DesktopShaderAdapter.compileWithout(false, true,
					() -> ShaderProgram.prependVertexCode + "|" + ShaderProgram.prependFragmentCode));
			assertEquals("V", ShaderProgram.prependVertexCode);
			assertEquals("F", ShaderProgram.prependFragmentCode);
		}
		finally {
			ShaderProgram.prependVertexCode = vertex;
			ShaderProgram.prependFragmentCode = fragment;
		}
	}

	@Test
	void osCheckMatchesMacOsOnly() {
		assertTrue(DesktopShaderAdapter.isMacDesktop("Mac OS X"));
		assertFalse(DesktopShaderAdapter.isMacDesktop("Windows 11"));
		assertFalse(DesktopShaderAdapter.isMacDesktop("Linux"));
		assertFalse(DesktopShaderAdapter.isMacDesktop(null));
	}
}
