package dev.utya.client.widgets;

import dev.utya.client.Modules;
import dev.utya.client.module.Module;
import dev.utya.client.module.Widget;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Fx;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class ModuleListWidget extends Widget {
	private static final float ROW = 11, PAD = 4, TEXT = 7;
	private final ModeSetting paint = add(new ModeSetting("Цвет", "Тема", "Радуга", "Белый"));
	private final BoolSetting background = add(new BoolSetting("Фон", true));
	private final BoolSetting stripe = add(new BoolSetting("Полоска", true));
	private final Map<Module, Anim> anims = new HashMap<>();
	private List<Module> rows = List.of();

	public ModuleListWidget() {
		super("Список модулей", "Включённые модули столбиком с плавным появлением", Icons.LIST, 0.996, 0.5);
	}

	private float shown(Module m) {
		return anims.computeIfAbsent(m, k -> new Anim(0)).update(m.enabled ? 1 : 0, 0.2f);
	}

	private static float width(Module m) {
		return Font2D.MEDIUM.width(m.name, TEXT) + PAD * 2;
	}

	@Override
	protected float w(boolean preview) {
		rows = Modules.ALL.stream().filter(m -> !(m instanceof Widget) && shown(m) > 0.01f).sorted(Comparator.comparingDouble(m -> -width(m))).toList();
		return rows.stream().map(ModuleListWidget::width).reduce(40f, Math::max) + 2;
	}

	@Override
	protected float h(boolean preview) {
		return Math.max(rows.stream().map(m -> anims.get(m).get() * ROW).reduce(0f, Float::sum), ROW);
	}

	@Override
	protected void render(GuiGraphicsExtractor g, float w, float h, boolean preview) {
		boolean right = x.f() > 0.5f;
		float y = 0;
		for (int i = 0; i < rows.size(); i++) {
			Module m = rows.get(i);
			float a = anims.get(m).get(), rw = width(m), x0 = right ? w - rw - 2 + (1 - a) * rw : 2 - (1 - a) * rw;
			int c = color(i);
			Render2D.push(a);
			if (background.on()) Render2D.rect(g, x0, y, rw, ROW, 0xB80E0F12);
			if (stripe.on()) Render2D.rect(g, right ? x0 + rw : x0 - 2, y, 2, ROW, c);
			Font2D.MEDIUM.draw(g, m.name, x0 + PAD, y + ROW / 2, TEXT, paint.is("Белый") ? Theme.TEXT : c);
			Render2D.pop();
			y += ROW * a;
		}
	}

	private int color(int i) {
		if (paint.is("Радуга")) return ARGB.opaque(Fx.rainbow(i * 0.04f));
		return ARGB.srgbLerp(0.15f + 0.15f * Mth.sin(System.currentTimeMillis() % 100_000 / 400f - i * 0.5f), Theme.ACCENT, 0xFFFFFFFF);
	}
}
