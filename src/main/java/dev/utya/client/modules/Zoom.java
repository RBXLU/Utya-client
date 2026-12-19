package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Icons;
import net.minecraft.client.KeyMapping;

public class Zoom extends Module {
	public static KeyMapping key;
	private final NumSetting factor = add(new NumSetting("Кратность", 4, 1.5, 10, 0.5, "x"));
	private final NumSetting speed = add(new NumSetting("Скорость зума", 1, 0.25, 2, 0.05, "x"));
	private final BoolSetting smooth = add(new BoolSetting("Плавная камера", true));
	private final BoolSetting scroll = add(new BoolSetting("Колесо мыши меняет зум", true));
	private final Anim anim = new Anim(1);
	private float extra = 1;
	private boolean zoomed, smoothBefore;

	public Zoom() {
		super("Зум", "Приближение на клавишу (по умолчанию C)", Category.VISUAL, Icons.ZOOM);
		enabled = true;
	}

	public boolean active() {
		return enabled && key.isDown() && mc.gui.screen() == null;
	}

	@Override
	public void tick() {
		boolean now = active();
		if (now == zoomed) return;
		zoomed = now;
		if (now) {
			extra = 1;
			smoothBefore = mc.options.smoothCamera;
			if (smooth.on()) mc.options.smoothCamera = true;
		} else mc.options.smoothCamera = smoothBefore;
	}

	public boolean onScroll(double amount) {
		if (!active() || !scroll.on()) return false;
		extra = Math.clamp(extra * (amount > 0 ? 1.15f : 1 / 1.15f), 0.5f, 3f);
		return true;
	}

	public float fov(float fov) {
		return fov / anim.update(active() ? Math.max(1, factor.f() * extra) : 1, 0.3f * speed.f());
	}
}
