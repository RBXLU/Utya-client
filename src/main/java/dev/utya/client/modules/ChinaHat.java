package dev.utya.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class ChinaHat extends Module {
	private static final int SEGMENTS = 36;
	private final ColorSetting color = add(new ColorSetting("Цвет", 0.13f));
	private final BoolSetting rainbow = add(new BoolSetting("Радуга", true));
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.6, 1.6, 0.05, "x"));
	private final NumSetting clear = add(new NumSetting("Прозрачность", 0.45, 0.1, 0.9, 0.05));

	public ChinaHat() {
		super("Китайская шляпа", "Полупрозрачный конус над головой, видишь только ты", Category.VISUAL, Icons.CONE);
	}

	private void cone(PoseStack.Pose pose, VertexConsumer buf, boolean helmet) {
		float r = 0.5f * size.f(), base = helmet ? -0.6f : -0.53f, top = base - 0.3f * size.f(), a = 1 - clear.f();
		for (int i = 0; i < SEGMENTS; i++) {
			float a0 = i * Mth.TWO_PI / SEGMENTS, a1 = (i + 1) * Mth.TWO_PI / SEGMENTS;
			int c0 = rainbow.on() ? Fx.rainbow((float) i / SEGMENTS) : color.rgb(), c1 = rainbow.on() ? Fx.rainbow((i + 1f) / SEGMENTS) : c0;
			float x0 = Mth.cos(a0) * r, z0 = Mth.sin(a0) * r, x1 = Mth.cos(a1) * r, z1 = Mth.sin(a1) * r;
			buf.addVertex(pose, 0, top, 0).setColor(ARGB.color(a * 0.35f, c0));
			buf.addVertex(pose, 0, top, 0).setColor(ARGB.color(a * 0.35f, c1));
			buf.addVertex(pose, x1, base, z1).setColor(ARGB.color(a, c1));
			buf.addVertex(pose, x0, base, z0).setColor(ARGB.color(a, c0));
			buf.addVertex(pose, x0, base, z0).setColor(ARGB.color(Math.min(1, a + 0.3f), c0));
			buf.addVertex(pose, x1, base, z1).setColor(ARGB.color(Math.min(1, a + 0.3f), c1));
			buf.addVertex(pose, x1, base + 0.02f, z1).setColor(ARGB.color(Math.min(1, a + 0.3f), c1));
			buf.addVertex(pose, x0, base + 0.02f, z0).setColor(ARGB.color(Math.min(1, a + 0.3f), c0));
		}
	}

	public static class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
		public Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
			super(parent);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
			if (!Modules.CHINA_HAT.enabled || state.isInvisible || mc.player == null || state.id != mc.player.getId()) return;
			boolean helmet = !state.headEquipment.isEmpty();
			pose.pushPose();
			getParentModel().root().translateAndRotate(pose);
			getParentModel().head.translateAndRotate(pose);
			out.submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, buf) -> Modules.CHINA_HAT.cone(p, buf, helmet));
			pose.popPose();
		}
	}
}
