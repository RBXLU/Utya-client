package dev.utya.client.widgets;

import dev.utya.client.Modules;
import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ResourcesWidget extends Widget {
	private static final Item[] ITEMS = {Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD};
	private static final int[] COLORS = {0xFFDDE1E8, 0xFFFFC83D, 0xFF5EE7F0, 0xFF4ADE80};
	private static final int[] SAMPLE = {48, 12, 4, 2};
	private static final float H = 18, PAD = 5, TEXT = 7.5f;
	private final BoolSetting zeros = add(new BoolSetting("Показывать нули", false));
	private final BoolSetting onlyBedWars = add(new BoolSetting("Только в Bed Wars", true));
	private final int[] counts = new int[4], snapshot = new int[4];
	private final long[] changed = new long[4];
	private final Anim[] presence = {new Anim(0), new Anim(0), new Anim(0), new Anim(0)};
	private final Anim width = new Anim(40);

	public ResourcesWidget() {
		super("Ресурсы", "Железо, золото, алмазы и изумруды в инвентаре", Icons.GEM, 0.5, 0.79);
	}

	@Override
	protected boolean visible() {
		return (!onlyBedWars.on() || Modules.ISLANDS.inBedWars()) && (zeros.on() || counts[0] + counts[1] + counts[2] + counts[3] > 0);
	}

	@Override
	protected float w(boolean preview) {
		float target = PAD * 2 - 6;
		for (int i = 0; i < 4; i++) {
			int count = counts[i];
			int shown = preview && count == 0 ? SAMPLE[i] : count;
			float p = presence[i].update(shown > 0 || zeros.on() ? 1 : 0, 0.2f);
			target += cell(shown) * p;
		}
		return width.update(Math.max(target, 30), 0.25f);
	}

	@Override
	protected float h(boolean preview) {
		return H;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		g.enableScissor(0, 0, (int) Math.ceil(w), (int) Math.ceil(h));
		float x = PAD;
		for (int i = 0; i < 4; i++) {
			float p = presence[i].get();
			if (p < 0.01f) continue;
			int shown = preview && counts[i] == 0 ? SAMPLE[i] : counts[i];
			float flash = 1 - Anim.since(changed[i], 700);
			Render2D.push(p);
			Font2D.ICON.icon(g, Icons.GEM, x + 4, h / 2, 8, 0, shown == 0 ? Theme.DIM : COLORS[i]);
			Font2D.BOLD.draw(g, String.valueOf(shown), x + 11, h / 2 - flash * 1.5f, TEXT, shown == 0 ? Theme.DIM : ARGB.srgbLerp(flash, Theme.TEXT, Theme.ACCENT));
			Render2D.pop();
			x += cell(shown) * p;
		}
		g.disableScissor();
	}

	private float cell(int count) {
		return Font2D.BOLD.width(String.valueOf(count), TEXT) + 17;
	}

	int count(int index) {
		return counts[index];
	}

	int color(int index) {
		return COLORS[index];
	}

	@Override
	public void tick() {
		if (mc.player == null || !(enabled || Modules.BANK.enabled)) {
			Arrays.fill(counts, 0);
			return;
		}
		Arrays.fill(snapshot, 0);
		for (ItemStack stack : mc.player.getInventory().getNonEquipmentItems()) {
			if (stack.isEmpty()) continue;
			for (int i = 0; i < ITEMS.length; i++) if (stack.is(ITEMS[i])) {
				snapshot[i] += stack.getCount();
				break;
			}
		}
		for (int i = 0; i < counts.length; i++) {
			if (snapshot[i] > counts[i]) changed[i] = System.currentTimeMillis();
			counts[i] = snapshot[i];
		}
	}
}
