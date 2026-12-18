package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Rules;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import org.jspecify.annotations.Nullable;

public class FreeLook extends Module {
	public static KeyMapping key;
	private @Nullable CameraType before;
	public float yaw, pitch;

	public FreeLook() {
		super("Свободный обзор", "Пока зажат Left Alt, камера крутится вокруг тебя, а персонаж смотрит прямо. На Hypixel выключен", Category.UTIL, Icons.MOVE_3D);
	}

	public boolean active() {
		return before != null;
	}

	public boolean turn(double dx, double dy) {
		if (!active()) return false;
		yaw += (float) dx * 0.15f;
		pitch = Math.clamp(pitch + (float) dy * 0.15f, -90f, 90f);
		return true;
	}

	@Override
	public void tick() {
		boolean want = enabled && key.isDown() && !Rules.strict() && mc.player != null;
		if (want && before == null) {
			before = mc.options.getCameraType();
			yaw = mc.player.getYRot();
			pitch = mc.player.getXRot();
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		} else if (!want && before != null) {
			mc.options.setCameraType(before);
			before = null;
		}
	}
}
