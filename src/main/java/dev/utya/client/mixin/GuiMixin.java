package dev.utya.client.mixin;

import dev.utya.client.Modules;
import dev.utya.client.gui.UtyaOptionsScreen;
import dev.utya.client.gui.UtyaPauseScreen;
import dev.utya.client.gui.UtyaTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
abstract class GuiMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen utya$swap(Screen screen) {
		Minecraft mc = Minecraft.getInstance();
		Class<?> type = screen == null ? null : screen.getClass();
		if ((type == TitleScreen.class || screen == null && mc.level == null) && Modules.UI.on(Modules.UI.title) && !mc.isDemo()) return new UtyaTitleScreen();
		if (type == PauseScreen.class && ((PauseScreen) screen).showsPauseMenu() && Modules.UI.on(Modules.UI.pause)) return new UtyaPauseScreen();
		if (type == OptionsScreen.class && Modules.UI.on(Modules.UI.options)) return new UtyaOptionsScreen(((OptionsScreen) screen).getLastScreen(), mc.options);
		return screen;
	}
}
