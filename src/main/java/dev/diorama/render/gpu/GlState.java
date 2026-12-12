package dev.diorama.render.gpu;

//? if >=26.3 {
import com.mojang.renderpearl.backend.opengl.GlStateManager;
//?} else if >=1.21.5 {
/*import com.mojang.blaze3d.opengl.GlStateManager;
*///?} else {
/*import com.mojang.blaze3d.platform.GlStateManager;
*///?}

/**
 * The OpenGL state Minecraft keeps a copy of, which the raw OpenGL bake changes only through
 * Minecraft's own calls so that copy stays true; vanilla skips calls its copy says are already
 * done. The few that differ between versions are here.
 */
final class GlState {
	private GlState() {
	}

	//? if >=26.4 {
	/*// 26.4 keeps this state per device; its GL calls are no longer static. The raw OpenGL bake is
	// optional (the Blaze3D bake is the default), so reach the OpenGL device's copy reflectively.
	private static @org.jspecify.annotations.Nullable GlStateManager manager;

	private static GlStateManager gl() {
		if (manager == null) {
			try {
				Object device = com.mojang.blaze3d.systems.RenderSystem.getDevice();
				java.lang.reflect.Field backend = device.getClass().getDeclaredField("backend");
				backend.setAccessible(true);
				Object gl = backend.get(device);
				java.lang.reflect.Method stateManager = gl.getClass().getDeclaredMethod("stateManager");
				stateManager.setAccessible(true);
				manager = (GlStateManager) stateManager.invoke(gl);
			} catch (ReflectiveOperationException | ClassCastException e) {
				throw new IllegalStateException("The raw OpenGL bake needs the OpenGL backend", e);
			}
		}
		return manager;
	}
	*///?} else {
	// The calls are static; this only keeps one spelling of them for every version.
	private static GlStateManager gl() {
		return null;
	}
	//?}

	static void bindFramebuffer(int target, int framebuffer) {
		gl()._glBindFramebuffer(target, framebuffer);
	}

	static void activeTexture(int unit) {
		gl()._activeTexture(org.lwjgl.opengl.GL13C.GL_TEXTURE0 + unit);
	}

	static void bindTexture(int texture) {
		gl()._bindTexture(texture);
	}

	static void blend(boolean on) {
		//? if >=26.2 {
		// Blending is kept per attachment; the bake draws to at most two.
		for (int i = 0; i < 2; i++) {
			if (on) {
				gl()._enableBlend(i);
			} else {
				gl()._disableBlend(i);
			}
		}
		//?} else {
		/*if (on) {
			gl()._enableBlend();
		} else {
			gl()._disableBlend();
		}
		*///?}
	}

	static void blendFuncSeparate(int srcColor, int dstColor, int srcAlpha, int dstAlpha) {
		gl()._blendFuncSeparate(srcColor, dstColor, srcAlpha, dstAlpha);
	}

	static void depthTest(boolean on) {
		if (on) {
			gl()._enableDepthTest();
		} else {
			gl()._disableDepthTest();
		}
	}

	static void depthFunc(int func) {
		gl()._depthFunc(func);
	}

	static void depthMask(boolean write) {
		gl()._depthMask(write);
	}

	static void colorMaskAll() {
		//? if >=26.1 {
		gl()._colorMask(15);
		//?} else {
		/*gl()._colorMask(true, true, true, true);
		*///?}
	}

	static void noCullNoScissor() {
		gl()._disableCull();
		gl()._disableScissorTest();
	}

	static void cull(boolean on) {
		if (on) {
			gl()._enableCull();
		} else {
			gl()._disableCull();
		}
	}

	static void scissor(boolean on) {
		if (on) {
			gl()._enableScissorTest();
		} else {
			gl()._disableScissorTest();
		}
	}

	static void colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
		//? if >=26.1 {
		gl()._colorMask((red ? 1 : 0) | (green ? 2 : 0) | (blue ? 4 : 0) | (alpha ? 8 : 0));
		//?} else {
		/*gl()._colorMask(red, green, blue, alpha);
		*///?}
	}

	/** Blending as it was on the first two attachments; before 26.2 there is one switch for all. */
	static void restoreBlend(boolean first, boolean second) {
		//? if >=26.2 {
		for (int i = 0; i < 2; i++) {
			if (i == 0 ? first : second) {
				gl()._enableBlend(i);
			} else {
				gl()._disableBlend(i);
			}
		}
		//?} else {
		/*if (first) {
			gl()._enableBlend();
		} else {
			gl()._disableBlend();
		}
		*///?}
	}

	static void viewport(int width, int height) {
		//? if >=26.4 {
		/*// Vanilla no longer keeps a copy of this one.
		org.lwjgl.opengl.GL11C.glViewport(0, 0, width, height);
		*///?} else {
		gl()._viewport(0, 0, width, height);
		//?}
	}

	static void viewportAt(int x, int y, int width, int height) {
		//? if >=26.4 {
		/*// Vanilla no longer keeps a copy of this one.
		org.lwjgl.opengl.GL11C.glViewport(x, y, width, height);
		*///?} else {
		gl()._viewport(x, y, width, height);
		//?}
	}

	static void useProgram(int program) {
		//? if >=26.4 {
		/*// Vanilla no longer keeps a copy of this one.
		org.lwjgl.opengl.GL20C.glUseProgram(program);
		*///?} else {
		gl()._glUseProgram(program);
		//?}
	}

	static void bindVertexArray(int vao) {
		//? if >=26.4 {
		/*// Vanilla no longer keeps a copy of this one.
		org.lwjgl.opengl.GL30C.glBindVertexArray(vao);
		*///?} else {
		gl()._glBindVertexArray(vao);
		//?}
	}

	/** Before 1.21.5 vanilla's immediate-mode uploader remembers the last buffer it bound. */
	static void forgetBuffers() {
		//? if <1.21.5 {
		/*com.mojang.blaze3d.vertex.BufferUploader.invalidate();
		*///?}
	}
}
