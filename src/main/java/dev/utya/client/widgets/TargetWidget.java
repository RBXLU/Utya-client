package dev.utya.client.widgets;

import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Target;
import dev.utya.client.util.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.jspecify.annotations.Nullable;

public class TargetWidget extends Widget {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final float W = 168, H = 50, HEAD = 36, PAD = 7, TX = PAD + HEAD + 8;
	private final BoolSetting items = add(new BoolSetting("Предмет в руке и броня", true));
	private final BoolSetting info = add(new BoolSetting("Дистанция и пинг", true));
	private final BoolSetting colored = add(new BoolSetting("Цвет полосы по здоровью", true));
	private final Anim hp = new Anim(1), ghost = new Anim(1);
	private @Nullable Avatar last;
	private static final String[] SAMPLE = {"diamond_sword", "iron_helmet", "iron_chestplate", "chainmail_leggings", "iron_boots"};

	public TargetWidget() {
		super("Цель", "Игрок, с которым ты недавно дрался: голова, ник, здоровье, предмет в руке, броня, пинг", Icons.FACE, 0.7, 0.74);
		enabled = true;
	}

	@Override
	protected boolean visible() {
		return Target.get() != null;
	}

	@Override
	protected float w(boolean preview) {
		return W;
	}

	@Override
	protected float h(boolean preview) {
		return items.on() || info.on() ? H : H - 12;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		Avatar p = Target.get();
		if (p == null && !preview) p = last;
		if (p != last) {
			hp.set(p == null ? 0.725f : Math.clamp(health(p) / Math.max(p.getMaxHealth(), 1), 0, 1));
			ghost.set(hp.get());
			last = p;
		}
		boolean dead = p != null && p.isDeadOrDying();
		float health = p == null ? 14.5f : dead ? 0 : health(p), max = p == null ? 20 : Math.max(p.getMaxHealth(), 1);
		float frac = hp.update(Math.clamp(health / max, 0, 1), 0.25f), trail = ghost.update(frac, frac < ghost.get() ? 0.04f : 0.25f);
		panel(g, w, h);
		float hurt = p == null ? 0 : p.hurtTime / 10f, head = items.on() || info.on() ? HEAD : HEAD - 12;
		PlayerFaceExtractor.extractRenderState(g, skin(p), (int) PAD, (int) PAD, (int) head, Render2D.tint(ARGB.srgbLerp(hurt, 0xFFFFFFFF, 0xFFFF5050)));
		Render2D.border(g, PAD - 0.5f, PAD - 0.5f, head + 1, head + 1, 3, 0x33FFFFFF);
		String name = p == null ? "Утя" : p.getName().getString();
		int team = p == null ? 0xFFFFFF : p.getTeamColor();
		Font2D.BOLD.draw(g, Font2D.BOLD.ellipsis(name, 8, W - TX - 46), TX, PAD + 5, 8, team == 0xFFFFFF ? Theme.TEXT : 0xFF000000 | team);
		String value = dead ? "Повержен" : String.format(Locale.ROOT, "%.1f", health);
		int color = dead ? Theme.GOOD : bar(frac);
		Font2D.BOLD.drawRight(g, value, w - PAD - (dead ? 0 : 10), PAD + 5, 7.5f, color);
		if (!dead) Font2D.ICON.icon(g, Icons.HEART, w - PAD - 4, PAD + 5, 7.5f, 0, color);
		float by = PAD + 13, bw = w - TX - PAD;
		Render2D.roundRect(g, TX, by, bw, 4, 2, 0x1FFFFFFF);
		Render2D.roundRect(g, TX, by, bw * trail, 4, 2, 0x66FFFFFF);
		Render2D.roundRect(g, TX, by, bw * frac, 4, 2, color);
		float row = PAD + 23;
		float space = bw;
		if (info.on()) {
			PlayerInfo net = p == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
			String text = String.format(Locale.ROOT, Lang.tr("%.1f м"), p == null ? 3.4f : Target.distance()) + (net == null && p != null ? "" : " · " + Lang.tr("%d мс").formatted(net == null ? 42 : net.getLatency()));
			Font2D.MEDIUM.drawRight(g, text, w - PAD, row + 6, 6.5f, Theme.MUTED);
			space -= Font2D.MEDIUM.width(text, 6.5f) + 3;
		}
		if (items.on()) equipment(g, p, row, space);
	}

	private void equipment(GuiGraphicsExtractor g, @Nullable Avatar p, float y, float space) {
		List<ItemStack> items = new ArrayList<>();
		if (p != null) for (EquipmentSlot slot : SLOTS) {
			ItemStack stack = p.getItemBySlot(slot);
			if (!stack.isEmpty()) items.add(stack);
		}
		int count = p == null ? SAMPLE.length : items.size();
		if (count == 0 || space <= count) return;
		float step = Math.min(13, space / count), size = step - 1;
		for (int i = 0; i < count; i++) {
			float x = TX + step * i, top = y + 6 - size / 2;
			if (p == null) previewIcon(g, "item/" + SAMPLE[i], x, top, size);
			else {
				g.pose().pushMatrix();
				g.pose().translate(x, top);
				g.pose().scale(size / 16, size / 16);
				g.item(items.get(i), 0, 0);
				g.pose().popMatrix();
			}
		}
	}

	private int bar(float frac) {
		return colored.on() ? 0xFF000000 | Mth.hsvToRgb(frac / 3, 0.6f, 1) : Theme.ACCENT;
	}

	private PlayerSkin skin(@Nullable Avatar p) {
		if (p instanceof ClientAvatarEntity c) return c.getSkin();
		return mc.player != null ? mc.player.getSkin() : DefaultPlayerSkin.getDefaultSkin();
	}

	public static float health(LivingEntity p) {
		Scoreboard board = p.level().getScoreboard();
		Objective below = board.getDisplayObjective(DisplaySlot.BELOW_NAME);
		if (below != null && (below.getRenderType() == ObjectiveCriteria.RenderType.HEARTS || below.getDisplayName().getString().contains("❤"))) {
			ReadOnlyScoreInfo score = board.getPlayerScoreInfo(p, below);
			if (score != null) return score.value();
		}
		return p.getHealth() + p.getAbsorptionAmount();
	}
}
