package dev.utya.client.modules;

import dev.utya.client.Hub;
import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Covers;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MusicTags extends Module {
	private static final double RANGE = 24;
	private final NumSetting size = add(new NumSetting("Размер", 1, 0.6, 1.6, 0.1, "x"));
	private final List<Card> frame = new ArrayList<>();

	private record Card(int id, Hub.Song song, Vec3 pos, boolean name, boolean score) {}

	public MusicTags() {
		super("Музыка над головой", "Что слушают игроки с Utya Client рядом с тобой: обложка, название и исполнитель", Category.VISUAL, Icons.MUSIC);
		enabled = true;
	}

	public void capture(EntityRenderState state) {
		if (!enabled || mc.level == null || !(state instanceof AvatarRenderState avatar) || state.distanceToCameraSq > RANGE * RANGE || !(mc.level.getEntity(avatar.id) instanceof Player p)) return;
		if (p == mc.player ? !mc.gameRenderer.mainCamera().isDetached() : state.nameTag == null) return;
		Hub.Song song = p == mc.player ? Modules.PLAYER.song() : Hub.song(p.getGameProfile().name());
		if (song == null || frame.size() > 64 || frame.stream().anyMatch(c -> c.id == avatar.id)) return;
		frame.add(new Card(avatar.id, song, new Vec3(state.x, state.y, state.z).add(state.nameTagAttachment == null ? new Vec3(0, state.boundingBoxHeight, 0) : state.nameTagAttachment), state.nameTag != null, state.scoreText != null));
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (mc.level != null && mc.player != null && !Modules.FOCUS.hidesAmbient()) {
			Vec3 eye = mc.gameRenderer.mainCamera().position();
			frame.sort(Comparator.comparingDouble(c -> -c.pos.distanceToSqr(eye)));
			frame.forEach(c -> draw(g, c, eye));
		}
		frame.clear();
	}

	private void draw(GuiGraphicsExtractor g, Card c, Vec3 eye) {
		boolean pills = Modules.NAME_TAGS.enabled && c.name;
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f, dist = (float) Math.max(c.pos.distanceTo(eye), 1), f = Math.clamp(48 / dist, 5, 9) * size.f();
		float[] s = Render2D.project(c.pos.add(0, pills ? 0 : c.name ? 0.8 + (c.score ? 0.26 : 0) : 0.3, 0), cx, cy);
		if (Math.abs(s[0]) > cx * 1.2f || Math.abs(s[1]) > cy * 1.4f || mc.level.clip(new ClipContext(eye, c.pos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return;
		String title = Font2D.MEDIUM.ellipsis(c.song.title(), f * 0.85f, f * 12), artist = Font2D.MEDIUM.ellipsis(c.song.artist(), f * 0.7f, f * 12);
		float text = Math.max(Font2D.MEDIUM.width(title, f * 0.85f), Font2D.MEDIUM.width(artist, f * 0.7f)), h = f * 2.9f, pad = f * 0.35f, cover = h - pad * 2, tx = pad + cover + f * 0.5f, w = tx + text + f * 0.7f;
		float x = cx + s[0] - w / 2, y = cy + s[1] - h - (pills ? f * (c.score ? 4.6f : 2.7f) : 0);
		Render2D.push(Math.clamp((float) (RANGE - dist) / 3, 0, 1));
		Render2D.shadow(g, x, y, w, h, f * 0.8f, 0x55000000);
		Render2D.roundRect(g, x, y, w, h, f * 0.75f, 0xC70F1115);
		Covers.draw(g, c.song.cover(), x + pad, y + pad, cover);
		Font2D.MEDIUM.draw(g, title, x + tx, y + f * 0.95f, f * 0.85f, Theme.TEXT);
		Font2D.MEDIUM.draw(g, artist, x + tx, y + f * 1.8f, f * 0.7f, Theme.MUTED);
		if (c.song.length() > 0) {
			Render2D.roundRect(g, x + tx, y + h - f * 0.45f, text, f * 0.13f, f * 0.06f, 0x33FFFFFF);
			Render2D.roundRect(g, x + tx, y + h - f * 0.45f, text * Math.clamp((System.currentTimeMillis() - c.song.start()) / (float) c.song.length(), 0, 1), f * 0.13f, f * 0.06f, Theme.ACCENT);
		}
		Render2D.pop();
	}
}
