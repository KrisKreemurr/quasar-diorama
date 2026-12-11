//? if >=26.3 {
package dev.diorama.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.diorama.render.MinimapTexture;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Quasar MC minimap-texture-1: the game's GUI render first paints a fresh minimap recording into
 * {@link MinimapTexture}, and the private renderer that does it draws into that texture, not the screen.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererTargetMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void diorama$paintMinimap(CallbackInfo ci) {
		if ((Object) this != MinimapTexture.renderer) MinimapTexture.renderIfDirty();
	}

	@WrapOperation(method = "draw", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/GameRenderer;mainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
	private RenderTarget diorama$minimapTarget(GameRenderer gameRenderer, Operation<RenderTarget> original) {
		if ((Object) this == MinimapTexture.renderer && MinimapTexture.target != null) return MinimapTexture.target;
		return original.call(gameRenderer);
	}
}
//?}
