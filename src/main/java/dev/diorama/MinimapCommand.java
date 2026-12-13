package dev.diorama;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Quasar MC: {@code /minimap on|off} (bare {@code /minimap} toggles), the same switch as the "Show or hide minimap"
 * key (Xaero's Minimap only has the key; a command is handy for players who left the key unbound). Off, the minimap
 * isn't drawn and the map stops recording ({@link MapSession#recording()}): no frame time, no background mapping.
 */
public final class MinimapCommand {
	private MinimapCommand() {}

	public static <S> void register(CommandDispatcher<S> dispatcher) {
		dispatcher.register(LiteralArgumentBuilder.<S>literal("minimap")
			.executes(c -> set(!Settings.get().minimap))
			.then(LiteralArgumentBuilder.<S>literal("on").executes(c -> set(true)))
			.then(LiteralArgumentBuilder.<S>literal("off").executes(c -> set(false))));
	}

	private static int set(boolean on) {
		Settings s = Settings.get();
		s.minimap = on;
		s.save();
		Minecraft mc = Minecraft.getInstance();
		//? if >=26.1 {
		mc.gui.hud.getChat().addClientSystemMessage(Component.translatable(on ? "diorama.minimap.shown" : "diorama.minimap.hidden"));
		//?} else {
		/*mc.gui.getChat().addMessage(Component.translatable(on ? "diorama.minimap.shown" : "diorama.minimap.hidden"));
		*///?}
		return 1;
	}
}
