package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.util.Icons;
import net.minecraft.world.entity.Entity;

public class SelfName extends Module {
	public SelfName() {
		super("Свой ник", "Твой ник над головой, когда смотришь на себя от третьего лица", Category.VISUAL, Icons.USER);
	}

	public boolean shows(Entity entity) {
		return enabled && entity == mc.player && mc.gameRenderer.mainCamera().isDetached() && !mc.gui.hud.isHidden() && !entity.isInvisible();
	}
}
