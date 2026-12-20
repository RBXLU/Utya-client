package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.NameMask;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Utya;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringDecomposer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class NameTags extends Module {
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.6, 1.6, 0.1, "x"));
	private final NumSetting opacity = add(new NumSetting("Прозрачность фона", 0.7, 0.2, 1, 0.05));
	private final BoolSetting stripe = add(new BoolSetting("Цвет команды", true));
	private final List<Tag> frame = new ArrayList<>();

	private record Tag(@Nullable Component name, @Nullable Component score, Vec3 pos, boolean discrete) {}

	private record Run(StringBuilder text, int color, boolean icon) {}

	public NameTags() {
		super("Красивые ники", "Ники игроков на аккуратных плашках с цветом команды и меткой Utya", Category.VISUAL, Icons.USER);
	}

	public boolean capture(EntityRenderState state) {
		if (!enabled || !(state instanceof AvatarRenderState) || state.nameTagAttachment == null || state.nameTag == null && state.scoreText == null) return false;
		if (frame.size() > 256) frame.clear();
		frame.add(new Tag(state.nameTag, state.scoreText, new Vec3(state.x, state.y, state.z).add(state.nameTagAttachment), state.isDiscrete));
		return true;
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (mc.level == null || mc.player == null) {
			frame.clear();
			return;
		}
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		frame.sort((a, b) -> Double.compare(b.pos.distanceToSqr(eye), a.pos.distanceToSqr(eye)));
		for (Tag t : frame) {
			float[] s = Render2D.project(t.pos, cx, cy);
			if (Math.abs(s[0]) > cx * 1.2f || Math.abs(s[1]) > cy * 1.2f) continue;
			boolean hidden = mc.level.clip(new ClipContext(eye, t.pos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS;
			if (hidden && t.discrete) continue;
			float f = Math.clamp(48 / (float) Math.max(t.pos.distanceTo(eye), 1), 5, 9) * size.f(), x = cx + s[0], y = cy + s[1] - f * 1.4f;
			Render2D.push(hidden ? 0.35f : 1);
			if (t.score != null) {
				pill(g, runs(t.score), x, y, f * 0.8f, false);
				y -= f * 1.95f;
			}
			if (t.name != null) pill(g, runs(t.name), x, y, f, stripe.on());
			Render2D.pop();
		}
		frame.clear();
	}

	private void pill(GuiGraphicsExtractor g, List<Run> runs, float cx, float cy, float f, boolean team) {
		float w = 0, h = f * 1.9f, pad = f * 0.75f, dot = team ? f * 0.9f : 0;
		for (Run r : runs) w += r.icon ? f * 1.5f : Font2D.MEDIUM.width(r.text.toString(), f);
		int color = runs.stream().filter(r -> !r.icon && r.color != -1).findFirst().map(Run::color).orElse(Theme.ACCENT);
		float x = cx - (w + pad * 2 + dot) / 2, y = cy - h / 2, pen = x + pad + dot;
		Render2D.shadow(g, x, y, w + pad * 2 + dot, h, f * 0.8f, 0x55000000);
		Render2D.roundRect(g, x, y, w + pad * 2 + dot, h, h / 2, Render2D.alpha(0xFF0F1115, opacity.f()));
		if (team) Render2D.circle(g, x + pad + f * 0.2f, cy, f * 0.24f, color);
		for (Run r : runs) {
			if (r.icon) Utya.COOL.draw(g, pen + f * 0.05f, cy - f * 0.7f, f * 1.4f, 1);
			else Font2D.MEDIUM.draw(g, r.text.toString(), pen, cy, f, r.color == -1 ? Theme.TEXT : r.color);
			pen += r.icon ? f * 1.5f : Font2D.MEDIUM.width(r.text.toString(), f);
		}
	}

	private static List<Run> runs(Component text) {
		List<Run> out = new ArrayList<>();
		StringDecomposer.iterateFormatted(text, Style.EMPTY, (i, style, cp) -> {
			boolean icon = cp == 0xE000;
			int color = icon || style.getColor() == null ? -1 : 0xFF000000 | style.getColor().getValue();
			if (!out.isEmpty() && !icon && !out.getLast().icon && out.getLast().color == color) out.getLast().text.appendCodePoint(cp);
			else out.add(new Run(new StringBuilder().appendCodePoint(cp), color, icon));
			return true;
		});
		out.replaceAll(r -> r.icon ? r : new Run(new StringBuilder(NameMask.apply(r.text.toString())), r.color, false));
		return out;
	}
}
