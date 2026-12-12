//? if >=26.4 {
/*package dev.diorama.render.gpu;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// From 26.4 every render pass names a layout (its attachments' formats and subpasses), and a
// pipeline compiles against a subpass of one. The map's passes are all one subpass, so the layout
// follows from the textures drawn into: colours first, then any depth. Made once per set of formats.
public final class Layouts {
	private static final Map<List<GpuFormat>, RenderPassLayout> LAYOUTS = new ConcurrentHashMap<>();

	private Layouts() {
	}

	public static RenderPassLayout of(GpuTextureView... views) {
		return of(List.of(views));
	}

	public static RenderPassLayout of(List<GpuTextureView> views) {
		List<GpuFormat> formats = new ArrayList<>(views.size());
		for (GpuTextureView view : views) {
			formats.add(view.texture().getFormat());
		}
		return LAYOUTS.computeIfAbsent(List.copyOf(formats), key -> RenderPassLayout.simple(
			"Diorama " + key, key.getFirst(), key.subList(1, key.size()).toArray(GpuFormat[]::new)
		));
	}
}
*///?}
