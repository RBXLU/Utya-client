package dev.utya.client.modules;

import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ColorSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Rules;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.scores.PlayerTeam;

public class TeamHighlight extends Module {
	private final ModeSetting mode = add(new ModeSetting("Цвет обводки", "Цвет команды", "Свой"));
	private final ColorSetting color = add(new ColorSetting("Свой цвет", 0.33f));
	private final Int2IntOpenHashMap visible = new Int2IntOpenHashMap();

	public TeamHighlight() {
		super("Тиммейты", "Обводка союзников, только когда они в прямой видимости", Category.BEDWARS, Icons.USERS);
	}

	@Override
	public void tick() {
		visible.clear();
		if (!enabled || Rules.funtime() || mc.player == null || mc.level == null) return;
		for (Player p : mc.level.players()) {
			if (p == mc.player || p.isInvisible()) continue;
			int team = teamColor(p);
			if (team != -1 && team == teamColor(mc.player) && mc.player.hasLineOfSight(p)) visible.put(p.getId(), mode.is("Свой") ? color.rgb() : team);
		}
	}

	public int outline(Entity entity) {
		return visible.getOrDefault(entity.getId(), 0);
	}

	private static int teamColor(Player p) {
		DyedItemColor armor = p.getItemBySlot(EquipmentSlot.CHEST).get(DataComponents.DYED_COLOR);
		if (armor == null) armor = p.getItemBySlot(EquipmentSlot.HEAD).get(DataComponents.DYED_COLOR);
		if (armor != null) return armor.rgb() & 0xFFFFFF;
		PlayerTeam team = p.getTeam();
		return team != null && team.getColor().isPresent() ? team.getColor().get().rgb() & 0xFFFFFF : -1;
	}
}
