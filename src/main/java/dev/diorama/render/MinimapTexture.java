//? if >=26.3 {
package dev.diorama.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;

/**
 * Quasar MC minimap-texture-1: with "Whole minimap at radar rate" on, the minimap is painted into its own
 * window-sized texture on refresh frames, and every other frame hands the GUI one picture of it instead of
 * all its pieces again. Before, the replayed pieces still went through the GUI's layering, sorting and
 * meshing every frame: the minimap was most of the HUD's cost (~8 % of the render thread at 500 FPS).
 *
 * <p>A refresh frame draws as usual (and is recorded by {@link RadarCache}); just before the GUI renders that
 * frame, the recording is drawn again by a second, private GUI renderer into the texture. Its pixels end up
 * exactly where the screen's would, so the picture is blitted 1:1, premultiplied like the game's own
 * picture-in-picture panels.</p>
 */
public final class MinimapTexture {
	private MinimapTexture() {}

	/** The private renderer; GuiRendererTargetMixin points its draws at {@link #target}. */
	public static GuiRenderer renderer;
	public static RenderTarget target;
	private static GuiRenderState state;

	private static final List<RadarCache.Op> OPS = new ArrayList<>();
	private static ScreenRectangle area;
	private static boolean dirty;
	private static boolean ready;
	private static boolean failed;

	/** A refresh frame's recording: painted into the texture before this frame's GUI renders. */
	static void capture(List<RadarCache.Op> ops) {
		ready = false;
		OPS.clear();
		area = null;
		if (failed) return;
		int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
		for (RadarCache.Op op : ops) {
			if (op.kind() == RadarCache.Kind.PIP) return; // the private renderer has no picture-in-picture renderers
			ScreenRectangle b = op.bounds();
			if (b == null) continue;
			x0 = Math.min(x0, b.left());
			y0 = Math.min(y0, b.top());
			x1 = Math.max(x1, b.right());
			y1 = Math.max(y1, b.bottom());
		}
		if (x0 >= x1 || y0 >= y1) return;
		OPS.addAll(ops);
		area = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
		dirty = true;
	}

	/** Whether the last recording is in the texture, so {@link #blit} can stand in for it. */
	static boolean ready() {
		return ready && !failed && area != null;
	}

	static void forget() {
		OPS.clear();
		area = null;
		dirty = false;
		ready = false;
	}

	/** Adds the minimap's picture to the GUI where its pieces were. */
	static void blit(GuiRenderState into) {
		Minecraft mc = Minecraft.getInstance();
		int scale = mc.gameRenderer.gameRenderState().windowRenderState.guiScale;
		float w = target.width, h = target.height;
		ScreenRectangle a = area;
		into.addBlitToCurrentLayer(new BlitRenderState(net.minecraft.client.gui.GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
			TextureSetup.singleTexture(target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)),
			new Matrix3x2f(), a.left(), a.top(), a.right(), a.bottom(),
			a.left() * scale / w, a.right() * scale / w, 1F - a.top() * scale / h, 1F - a.bottom() * scale / h,
			-1, null));
	}

	/** Called at the start of the game's own GUI render: paints a fresh recording into the texture. */
	public static void renderIfDirty() {
		if (!dirty || failed) return;
		dirty = false;
		try {
			Minecraft mc = Minecraft.getInstance();
			RenderTarget main = mc.gameRenderer.mainRenderTarget();
			if (renderer == null) {
				state = new GuiRenderState();
				renderer = new GuiRenderer(state, mc.gameRenderer.featureRenderDispatcher(), List.of());
			}
			if (target == null || target.width != main.width || target.height != main.height) {
				if (target != null) target.destroyBuffers();
				target = new TextureTarget("Diorama minimap", main.width, main.height, GpuFormat.RGBA8_UNORM,
					main.getDepthTexture() != null ? main.getDepthTexture().getFormat() : null);
			}
			RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(),
				GuiRenderer.CLEAR_COLOR, target.getDepthTexture(), 0.0);
			for (RadarCache.Op op : OPS) RadarCache.apply(op, state);
			renderer.render();
			renderer.endFrame();
			ready = true;
		} catch (Throwable t) {
			failed = true;
			ready = false;
			org.slf4j.LoggerFactory.getLogger("Diorama").error("Quasar MC: minimap texture failed; the minimap goes back to replaying its pieces", t);
		}
	}
}
//?}
