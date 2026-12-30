package dev.utya.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.utya.client.Modules;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

public final class Ribbons {
	private static final Identifier WHITE = Identifier.fromNamespaceAndPath("utya", "textures/white.png");
	private static final RenderType GLOW = RenderTypes.eyes(Identifier.fromNamespaceAndPath("utya", "textures/ribbon.png"));
	private static final RenderStateDataKey<Ribbons> KEY = RenderStateDataKey.create();
	private final List<RibbonStrip> lines = new ArrayList<>();
	private final Vec3 eye;
	private final List<DuckMesh> ducks = new ArrayList<>();
	private final List<BiConsumer<PoseStack.Pose, VertexConsumer>> solids = new ArrayList<>();

	private Ribbons(Vec3 eye) {
		this.eye = eye;
	}

	public static void register() {
		LevelExtractionEvents.END_EXTRACTION.register(ctx -> {
			boolean ambient = !Modules.FOCUS.hidesAmbient() && (Modules.AURA.enabled || Modules.TRAILS.enabled || Modules.JUMP.enabled || Modules.PARADE.enabled);
			if (Minecraft.getInstance().player == null || !ambient && !Modules.TARGET_ESP.enabled && !Modules.KILL_EFFECT.enabled) return;
			Ribbons frame = new Ribbons(ctx.camera().position());
			float partial = ctx.deltaTracker().getGameTimeDeltaPartialTick(true);
			if (ambient) {
				Modules.AURA.extract(frame, partial);
				Modules.TRAILS.extract(frame, partial);
				Modules.JUMP.extract(frame, partial);
				Modules.PARADE.extract(frame, partial);
			}
			Modules.TARGET_ESP.extract(frame, partial);
			Modules.KILL_EFFECT.extract(frame, partial);
			if (!frame.lines.isEmpty() || !frame.ducks.isEmpty() || !frame.solids.isEmpty()) ctx.levelState().setData(KEY, frame);
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
			Ribbons frame = ctx.levelState().getData(KEY);
			if (frame == null) return;
			ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.debugQuads(), (pose, buf) -> frame.ducks.forEach(duck -> duck.render(pose, buf)));
			ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), GLOW, frame::glow);
			for (var solid : frame.solids) ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.entityCutout(WHITE), solid::accept);
		});
	}

	public Vec3 eye() {
		return eye;
	}

	public void duck(DuckMesh duck) {
		ducks.add(duck);
	}

	public void solid(BiConsumer<PoseStack.Pose, VertexConsumer> solid) {
		solids.add(solid);
	}

	public void begin(int capacity) {
		lines.add(new RibbonStrip(capacity));
	}

	public void point(Vec3 pos, float width, int rgb, float alpha) {
		point(pos.x, pos.y, pos.z, width, rgb, alpha);
	}

	public void point(double x, double y, double z, float width, int rgb, float alpha) {
		float dx = (float) (x - eye.x), dy = (float) (y - eye.y), dz = (float) (z - eye.z);
		alpha *= Math.clamp((dx * dx + dy * dy + dz * dz) * 2 - 0.08f, 0, 1);
		lines.getLast().add(dx, dy, dz, width, ARGB.color(alpha, ARGB.srgbLerp(0.65f, rgb, 0xFFFFFF)), ARGB.color(alpha * 0.55f, rgb));
	}

	private void glow(PoseStack.Pose pose, VertexConsumer buf) {
		RibbonStrip.Sink sink = (x, y, z, u, color) -> buf.addVertex(pose, x, y, z).setColor(color).setUv(u, 0.5f)
			.setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
		for (RibbonStrip line : lines) line.draw(sink);
	}
}
