package dev.utya.client.widgets;

import dev.utya.client.mixin.CooldownInstanceAccessor;
import dev.utya.client.mixin.ItemCooldownsAccessor;
import dev.utya.client.module.Widget;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Rules;
import dev.utya.client.util.Theme;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;

public class CooldownsWidget extends Widget {
	private static final float ROW = 20, PAD = 5, TEXT = 7.5f;
	private final Anim width = new Anim(80), height = new Anim(0);
	private List<Row> rows = List.of();

	private static final List<Row> SAMPLE = List.of(new Row(ItemStack.EMPTY, "ender_pearl", 0.6f, 0.6f), new Row(ItemStack.EMPTY, "wind_charge", 0.2f, 0.4f));

	private record Row(ItemStack stack, String icon, float left, float part) {
		String name() {
			return icon.isEmpty() ? stack.getHoverName().getString() : Component.translatable("item.minecraft." + icon).getString();
		}
	}

	public CooldownsWidget() {
		super("Перезарядки", "Предметы на перезарядке и сколько им осталось", Icons.HOURGLASS, 0.004, 0.3);
	}

	@Override
	protected boolean visible() {
		return !Rules.funtime() && mc.player != null && !((ItemCooldownsAccessor) mc.player.getCooldowns()).utya$cooldowns().isEmpty();
	}

	@Override
	protected float w(boolean preview) {
		rows = rows();
		if (rows.isEmpty() && preview) rows = SAMPLE;
		float target = 0;
		for (Row r : rows) target = Math.max(target, Font2D.MEDIUM.width(r.name(), TEXT) + Font2D.BOLD.width(time(r), TEXT));
		return width.update(target + 34 + PAD * 2, 0.25f);
	}

	@Override
	protected float h(boolean preview) {
		return height.update(Math.max(rows.size(), 1) * ROW + PAD * 2 - 2, 0.25f);
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		panel(g, w, h);
		g.enableScissor(0, 0, (int) Math.ceil(w), (int) Math.ceil(h));
		float y = PAD - 1;
		for (Row r : rows) {
			float tx = PAD + 21, cy = y + ROW / 2, bw = w - tx - PAD - 2;
			if (r.icon.isEmpty()) item(g, r.stack, (int) PAD, (int) cy - 8);
			else previewIcon(g, "item/" + r.icon, PAD, cy - 8, 16);
			Font2D.MEDIUM.draw(g, r.name(), tx, cy - 2, TEXT, Theme.TEXT);
			Font2D.BOLD.drawRight(g, time(r), w - PAD - 2, cy - 2, TEXT, Theme.ACCENT);
			Render2D.roundRect(g, tx, cy + 4, bw, 2, 1, 0x1FFFFFFF);
			Render2D.roundRect(g, tx, cy + 4, bw * r.part, 2, 1, Theme.ACCENT);
			y += ROW;
		}
		g.disableScissor();
	}

	private List<Row> rows() {
		if (mc.player == null) return List.of();
		ItemCooldowns cooldowns = mc.player.getCooldowns();
		ItemCooldownsAccessor access = (ItemCooldownsAccessor) cooldowns;
		float now = access.utya$tickCount() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		List<Row> list = new ArrayList<>();
		for (Map.Entry<Identifier, Object> e : access.utya$cooldowns().entrySet()) {
			CooldownInstanceAccessor c = (CooldownInstanceAccessor) e.getValue();
			float left = Math.max(c.utya$end() - now, 0);
			list.add(new Row(stack(cooldowns, e.getKey()), "", left / 20, left / Math.max(c.utya$end() - c.utya$start(), 1)));
		}
		list.sort(Comparator.comparingDouble(Row::left));
		return list;
	}

	private ItemStack stack(ItemCooldowns cooldowns, Identifier group) {
		for (ItemStack s : mc.player.getInventory()) if (!s.isEmpty() && cooldowns.getCooldownGroup(s).equals(group)) return s;
		return new ItemStack(BuiltInRegistries.ITEM.getValue(group));
	}

	private static String time(Row r) {
		return String.format(Lang.tr("%.1f с"), r.left);
	}
}
