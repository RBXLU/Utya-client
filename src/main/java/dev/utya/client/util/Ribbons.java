package dev.utya.client.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.utya.client.Modules;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

public final class Ribbons {
	private static final RenderStateDataKey<Ribbons> KEY = RenderStateDataKey.create();
	private final List<List<Point>> lines = new ArrayList<>();
	private final Vec3 eye;
	private final List<DuckMesh> ducks = new ArrayList<>();

	private Ribbons(Vec3 eye) {
		this.eye = eye;
	}

	public static void register() {
		LevelExtractionEvents.END_EXTRACTION.register(ctx -> {
			if (Minecraft.getInstance().player == null || Modules.FOCUS.hidesAmbient() || !Modules.AURA.enabled && !Modules.TRAILS.enabled && !Modules.JUMP.enabled && !Modules.PARADE.enabled) return;
			Ribbons frame = new Ribbons(ctx.camera().position());
			float partial = ctx.deltaTracker().getGameTimeDeltaPartialTick(true);
			Modules.AURA.extract(frame, partial);
			Modules.TRAILS.extract(frame, partial);
			Modules.JUMP.extract(frame, partial);
			Modules.PARADE.extract(frame, partial);
			if (!frame.lines.isEmpty() || !frame.ducks.isEmpty()) ctx.levelState().setData(KEY, frame);
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
			Ribbons frame = ctx.levelState().getData(KEY);
			if (frame != null) ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), RenderTypes.debugQuads(), frame::render);
		});
	}

	public Vec3 eye() {
		return eye;
	}

	public void duck(DuckMesh duck) {
		ducks.add(duck);
	}

	public void begin() {
		lines.add(new ArrayList<>());
	}

	public void point(Vec3 pos, float width, int rgb, float alpha) {
		Vec3 p = pos.subtract(eye);
		alpha *= Math.clamp((float) p.lengthSqr() * 2 - 0.08f, 0, 1);
		lines.getLast().add(new Point(p, width, ARGB.color(alpha, ARGB.srgbLerp(0.65f, rgb, 0xFFFFFF)), ARGB.color(alpha * 0.55f, rgb)));
	}

	private void render(PoseStack.Pose pose, VertexConsumer buf) {
		for (DuckMesh duck : ducks) duck.render(pose, buf);
		for (List<Point> line : lines) {
			Vec3 side = Vec3.ZERO;
			for (int i = 0; i < line.size(); i++) {
				Point a = line.get(Math.max(0, i - 1)), b = line.get(i), c = line.get(Math.min(line.size() - 1, i + 1));
				Vec3 normal = c.p.subtract(a.p).cross(b.p).normalize();
				Vec3 next = normal.lengthSqr() == 0 ? side : normal.scale(normal.dot(side) < 0 ? -b.width : b.width);
				if (i > 0) for (int sign = -1; sign <= 1; sign += 2) {
					a.vertex(pose, buf, side, 0, a.core);
					a.vertex(pose, buf, side, sign * 0.22f, a.edge);
					b.vertex(pose, buf, next, sign * 0.22f, b.edge);
					b.vertex(pose, buf, next, 0, b.core);
					a.vertex(pose, buf, side, sign * 0.22f, a.edge);
					a.vertex(pose, buf, side, sign, a.edge & 0xFFFFFF);
					b.vertex(pose, buf, next, sign, b.edge & 0xFFFFFF);
					b.vertex(pose, buf, next, sign * 0.22f, b.edge);
				}
				side = next;
			}
		}
	}

	private record Point(Vec3 p, float width, int core, int edge) {
		void vertex(PoseStack.Pose pose, VertexConsumer buf, Vec3 side, float k, int color) {
			buf.addVertex(pose, (float) (p.x + side.x * k), (float) (p.y + side.y * k), (float) (p.z + side.z * k)).setColor(color);
		}
	}
}
