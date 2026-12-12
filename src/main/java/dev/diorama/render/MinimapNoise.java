//? if >=1.21.6 {
package dev.diorama.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Quasar MC: static over the minimap, like a cheap GPS screen. One premade 256×256 noise texture, drawn at a
 * random offset that jumps at the radar's refresh rate (so the static flickers when the icons update). One
 * textured quad on a square minimap; a round one is drawn in 3-pixel rows cut to the circle.
 */
public final class MinimapNoise {
	private MinimapNoise() {}

	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("diorama", "textures/gui/minimap_noise.png");
	private static final int TEX = 256;
	private static final int ROW = 3;

	private static long frames;

	public static void draw(GuiGraphicsExtractor graphics, int x, int y, int size, boolean round, int percent, int fps, float opacity) {
		if (percent <= 0 || size <= 0) {
			return;
		}
		long step = fps <= 0 ? frames++ : System.nanoTime() / (1_000_000_000L / fps);
		long h = step * 0x9E3779B97F4A7C15L;
		h ^= h >>> 29;
		h *= 0xBF58476D1CE4E5B9L;
		h ^= h >>> 32;
		int src = Math.min(size, TEX - 32);
		int u = (int) Math.floorMod(h, (long) (TEX - src + 1));
		int v = (int) Math.floorMod(h >>> 20, (long) (TEX - src + 1));
		int alpha = Math.round(Math.min(1F, percent / 100F) * Math.max(0F, Math.min(1F, opacity)) * 255);
		if (alpha <= 0) {
			return;
		}
		int color = alpha << 24 | 0xFFFFFF;
		if (!round) {
			graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, TEXTURE, x, y, u, v, size, size, src, src, TEX, TEX, color);
			return;
		}
		float scale = src / (float) size;
		float r = size / 2F;
		for (int row = 0; row < size; row += ROW) {
			int rh = Math.min(ROW, size - row);
			float dy = row + rh / 2F - r;
			float half = (float) Math.sqrt(Math.max(0, r * r - dy * dy));
			int left = Math.round(r - half);
			int w = Math.round(2 * half);
			if (w <= 0) {
				continue;
			}
			int sw = Math.max(1, Math.round(w * scale));
			int sh = Math.max(1, Math.round(rh * scale));
			graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, TEXTURE, x + left, y + row, u + left * scale, v + row * scale, w, rh, sw, sh, TEX, TEX, color);
		}
	}
}
//?}
