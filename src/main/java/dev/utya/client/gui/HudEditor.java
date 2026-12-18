package dev.utya.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.utya.client.Config;
import dev.utya.client.Modules;
import dev.utya.client.Profiles;
import dev.utya.client.module.Widget;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

public class HudEditor extends Screen {
	private static final float CHIP = 18, TOP = 6;
	private static final String HINT = "Перетаскивай виджеты  ·  колесо — размер  ·  ПКМ — скрыть  ·  Esc — назад";
	private final Screen parent;
	private final Map<Object, Anim> anims = new HashMap<>();
	private final Anim open = new Anim(0);
	private final WidgetDrag drag = new WidgetDrag();
	private float left, scale = 1;

	public HudEditor(Screen parent) {
		super(Component.literal("HUD"));
		this.parent = parent;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		if (minecraft.level == null) {
			extractPanorama(g);
			extractBlurredBackground(g);
		}
		g.fill(0, 0, width, height, ARGB.multiplyAlpha(0x99080A10, open.get()));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		float a = open.update(1, 0.2f), mx = g.mouseX(), my = g.mouseY();
		Map<Widget, float[]> layout = layout();
		float bottom = layout.values().stream().map(p -> p[1]).reduce(Float::min).orElse((float) height) - 32;
		scale = Math.max(0.1f, (bottom - TOP) / height);
		left = (width - width * scale) / 2;
		Widget hovered = drag.dragging != null ? drag.dragging : WidgetDrag.at((mx - left) / scale, (my - TOP) / scale, false);
		Render2D.push(a);
		Render2D.roundRect(g, left - 2, TOP - 2, width * scale + 4, height * scale + 4, 5, 0x40000000);
		Render2D.border(g, left - 2, TOP - 2, width * scale + 4, height * scale + 4, 5, 0x4DFFFFFF);
		g.pose().pushMatrix();
		g.pose().translate(left, TOP);
		g.pose().scale(scale, scale);
		drag.guides(g);
		for (Widget w : Modules.WIDGETS) {
			w.draw(g, true);
			float t = anim(w).update(w == hovered ? 1 : 0, 0.3f);
			if (!w.enabled) continue;
			Render2D.border(g, w.left - 2.5f, w.top - 2.5f, w.width + 5, w.height + 5, 9, Render2D.alpha(Theme.ACCENT, 0.2f + 0.7f * t));
			if (t > 0.01f) label(g, w, t);
		}
		g.pose().popMatrix();
		pill(g, Lang.tr("Профиль «%s»").formatted(Lang.tr(Profiles.active.title)) + "  ·  " + Lang.tr(HINT), width / 2f, bottom + 8);
		chips(g, layout, mx, my);
		Render2D.pop();
		if (hovered != null || chipAt(layout, mx, my) != null) g.requestCursor(drag.dragging != null ? CursorTypes.RESIZE_ALL : CursorTypes.POINTING_HAND);
	}

	private void label(GuiGraphicsExtractor g, Widget w, float t) {
		String text = Lang.tr(w.name) + "  " + Math.round(w.size.f() * 100) + "%";
		float tw = Font2D.MEDIUM.width(text, 7) + 12, x = Math.clamp(w.left + w.width / 2 - tw / 2, 2, width - tw - 2);
		float y = w.top > 20 ? w.top - 17 : w.top + w.height + 5;
		Render2D.push(t);
		Render2D.roundRect(g, x, y, tw, 12, 6, Theme.ACCENT);
		Font2D.MEDIUM.draw(g, text, x + 6, y + 6, 7, Theme.ON_ACCENT);
		Render2D.pop();
	}

	private void pill(GuiGraphicsExtractor g, String text, float cx, float y) {
		float size = Math.min(7, (width - 32) / Font2D.MEDIUM.width(text, 1));
		float w = Font2D.MEDIUM.width(text, size) + 18;
		Render2D.shadow(g, cx - w / 2, y + 1, w, 16, 5, 0x59000000);
		Render2D.roundRect(g, cx - w / 2, y, w, 16, 8, Theme.WIDGET);
		Render2D.border(g, cx - w / 2, y, w, 16, 8, Theme.BORDER);
		Font2D.MEDIUM.drawCentered(g, text, cx, y + 8, size, Theme.MUTED);
	}

	private void chips(GuiGraphicsExtractor g, Map<Widget, float[]> layout, float mx, float my) {
		layout.forEach((w, pos) -> {
			float x = pos[0], y = pos[1], cw = chipWidth(w), on = anim(w.id + "#on").update(w.enabled ? 1 : 0, 0.25f);
			float hover = anim(w.id + "#hover").update(mx >= x && mx < x + cw && my >= y && my < y + CHIP ? 1 : 0, 0.3f);
			Render2D.shadow(g, x, y + 1, cw, CHIP, 5, 0x59000000);
			Render2D.roundRect(g, x, y, cw, CHIP, CHIP / 2, ARGB.srgbLerp(hover * 0.5f, Theme.WIDGET, Theme.ELEVATED));
			Render2D.roundRect(g, x, y, cw, CHIP, CHIP / 2, Render2D.alpha(Theme.ACCENT, on * 0.16f));
			Render2D.border(g, x, y, cw, CHIP, CHIP / 2, ARGB.srgbLerp(on, Theme.BORDER, Render2D.alpha(Theme.ACCENT, 0.55f)));
			Font2D.ICON.icon(g, w.icon, x + 11, y + CHIP / 2, 8, 0, ARGB.srgbLerp(on, Theme.MUTED, Theme.ACCENT));
			Font2D.MEDIUM.draw(g, w.name, x + 19, y + CHIP / 2, 7, ARGB.srgbLerp(on, Theme.MUTED, Theme.TEXT));
		});
	}

	private float chipWidth(Widget w) {
		return Font2D.MEDIUM.width(w.name, 7) + 27;
	}

	private Map<Widget, float[]> layout() {
		List<List<Widget>> rows = new ArrayList<>(List.of(new ArrayList<>()));
		float used = 0;
		for (Widget w : Modules.WIDGETS) {
			if (used + chipWidth(w) > width - 20 && !rows.getLast().isEmpty()) {
				rows.add(new ArrayList<>());
				used = 0;
			}
			rows.getLast().add(w);
			used += chipWidth(w) + 6;
		}
		Map<Widget, float[]> map = new LinkedHashMap<>();
		float y = height - 10 - rows.size() * (CHIP + 6) + 6;
		for (List<Widget> row : rows) {
			float x = (width - row.stream().map(this::chipWidth).reduce(-6f, (a, b) -> a + b + 6)) / 2;
			for (Widget w : row) {
				map.put(w, new float[] {x, y});
				x += chipWidth(w) + 6;
			}
			y += CHIP + 6;
		}
		return map;
	}

	private @Nullable Widget chipAt(Map<Widget, float[]> layout, float mx, float my) {
		for (Map.Entry<Widget, float[]> e : layout.entrySet()) {
			float[] p = e.getValue();
			if (mx >= p[0] && mx < p[0] + chipWidth(e.getKey()) && my >= p[1] && my < p[1] + CHIP) return e.getKey();
		}
		return null;
	}

	private Anim anim(Object key) {
		return anims.computeIfAbsent(key, k -> new Anim(0));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		float mx = (float) event.x(), my = (float) event.y();
		Widget chip = chipAt(layout(), mx, my);
		mx = (mx - left) / scale;
		my = (my - TOP) / scale;
		Widget w = WidgetDrag.at(mx, my, false);
		if (chip != null) chip.toggle();
		else if (w != null && event.isRightMouse()) w.enabled = false;
		else if (w != null && event.isLeftMouse()) drag.start(w, mx, my);
		else return false;
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		return drag.drag((event.x() - left) / scale, (event.y() - TOP) / scale, width, height);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return drag.release();
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		return WidgetDrag.resize((x - left) / scale, (y - TOP) / scale, scrollY, false);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() != InputConstants.KEY_ESCAPE) return false;
		onClose();
		return true;
	}

	@Override
	public void onClose() {
		Config.save();
		minecraft.gui.setScreen(parent);
	}
}
