package dev.utya.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Icons;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class ItemPhysics extends Module {
	public static final RenderStateDataKey<Boolean> GROUND = RenderStateDataKey.create(() -> "utya:ground");
	private final NumSetting spin = add(new NumSetting("Скорость вращения", 1, 0, 3, 0.1, "x"));

	public ItemPhysics() {
		super("Физика предметов", "Выброшенные предметы кувыркаются в падении и лежат на земле плашмя", Category.VISUAL, Icons.OPEN_BOX);
	}

	public void transform(PoseStack pose, ItemEntityRenderState state) {
		AABB box = state.item.getModelBoundingBox();
		boolean ground = state.getDataOrDefault(GROUND, false);
		float turn = state.ageInTicks * 0.25f * spin.f();
		if (box.getZsize() > 0.0625) {
			pose.translate(0, -(float) box.minY, 0);
			pose.mulPose(Axis.YP.rotation(ground ? state.bobOffset : state.bobOffset + turn));
			return;
		}
		pose.translate(0, (float) box.getZsize() * 0.75f * Math.max(state.count, 1) + 0.01f, 0);
		pose.mulPose(Axis.YP.rotation(state.bobOffset));
		pose.mulPose(Axis.XP.rotation(ground ? Mth.HALF_PI : Mth.HALF_PI + turn));
	}
}
