package dev.utya.client;

import dev.utya.client.module.Module;
import dev.utya.client.module.Widget;
import dev.utya.client.setting.*;
import dev.utya.client.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.List;
import static dev.utya.client.util.Render2D.*;
import static dev.utya.client.util.Theme.*;
import static dev.utya.client.util.Font2D.BOLD;

final class Panel extends Screen {
	private Module selected;
	private Widget drag;
	private boolean editing;
	private int offset, previous;
	private float dx, dy;
	private final Anim appear = new Anim(0);
	private final List<Widget> widgets =
		Modules.ALL.stream().filter(Widget.class ::isInstance).map(Widget.class ::cast).toList();

	Panel() {
		super(Component.literal("Utya Client"));
	}

	private int w() {
		return Math.min(width - 16, 380);
	}
	private int rows() {
		return Math.clamp((height - 90) / 24, 2, 12);
	}
	private int left() {
		return (width - w()) / 2;
	}
	private int top() {
		return (height - rows() * 24 - 70) / 2;
	}
	private List<Setting<?>> settings() {
		return selected.settings.stream().filter(s -> !s.hidden).toList();
	}
	private int total() {
		return selected == null ? Modules.ALL.size() : settings().size();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		if (editing) {
			for (Widget w : widgets)
				if (w.enabled)
					w.draw(g, true);
			BOLD.drawCentered(g, "Перетаскивай виджеты  ·  колесо — размер  ·  ПКМ — скрыть  ·  Esc — назад",
				width / 2f, height - 10, 6, TEXT);
			return;
		}
		int x = left(), y = top(), w = w();
		float a = appear.update(1, .22f);
		push(a);
		roundRect(g, x, y, w, rows() * 24 + 70, 10, PANEL);
		Utya.COOL.draw(g, x + 8, y + 5, 25, 1);
		BOLD.draw(g, selected == null ? "Utya Client" : "<  " + Lang.tr(selected.name), x + 38, y + 18, 10, TEXT);
		if (selected == null)
			BOLD.drawRight(g, "Редактор HUD", x + w - 12, y + 18, 8, ACCENT);
		for (int i = 0; i < Math.min(rows(), total() - offset); i++) {
			int r = y + 36 + i * 24, j = i + offset;
			boolean hover = mx >= x + 6 && mx < x + w - 6 && my >= r && my < r + 22;
			roundRect(g, x + 6, r, w - 12, 22, 5, hover ? ELEVATED : CARD);
			if (selected == null) {
				Module m = Modules.ALL.get(j);
				BOLD.draw(g, m.name, x + 14, r + 11, 8, m.enabled ? TEXT : MUTED);
				BOLD.drawRight(g, m.category.title, x + w - 75, r + 11, 7, MUTED);
				roundRect(g, x + w - 64, r + 5, 23, 12, 6, m.enabled ? ACCENT : OFF);
				circle(g, x + w - (m.enabled ? 47 : 58), r + 11, 4, m.enabled ? ON_ACCENT : TEXT);
				if (m.settings.stream().anyMatch(s -> !s.hidden))
					BOLD.drawCentered(g, ">", x + w - 21, r + 11, 9, ACCENT);
			} else {
				Setting<?> s = settings().get(j);
				String val = s instanceof NumSetting n ? n.text()
					: s instanceof BoolSetting b	   ? b.on() ? "+" : "−"
					: s instanceof ColorSetting		   ? "◆"
													   : Lang.tr(s.get().toString());
				BOLD.draw(g, BOLD.ellipsis(s.name, 8, w * .54f), x + 14, r + 11, 8, TEXT);
				BOLD.drawRight(g, BOLD.ellipsis(val, 8, w * .36f), x + w - 15, r + 11, 8,
					s instanceof ColorSetting c ? net.minecraft.util.ARGB.opaque(c.rgb()) : ACCENT);
				if (s instanceof NumSetting n)
					rect(g, x + 9, r + 20, (float) n.progress() * (w - 18), 1, ACCENT);
			}
		}
		if (total() > rows())
			rect(g, x + w - 4, y + 36 + offset * 24f * rows() / total(), 2, 24f * rows() * rows() / total(), ACCENT);
		int bottom = y + rows() * 24 + 51;
		BOLD.draw(g, "Тема", x + 12, bottom, 8, TEXT);
		for (int i = 0; i < COLORS.length; i++) {
			if (i == Modules.theme)
				circle(g, x + 58 + i * 19, bottom, 8, TEXT);
			circle(g, x + 58 + i * 19, bottom, 6, COLORS[i]);
		}
		BOLD.drawRight(g, selected == null ? Lang.tr("ПКМ") + " · " + Lang.tr("Настройки") : "−  /  +", x + w - 14,
			bottom, 7, MUTED);
		pop();
	}

	private Widget at(double x, double y) {
		for (Widget w : widgets.reversed())
			if (w.enabled && x >= w.left && x < w.left + w.width && y >= w.top && y < w.top + w.height)
				return w;
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
		double x = e.x(), y = e.y();
		boolean right = e.button() == 1;
		if (editing) {
			Widget w = at(x, y);
			if (w != null) {
				if (right)
					w.toggle();
				else {
					drag = w;
					dx = (float) x - w.left;
					dy = (float) y - w.top;
				}
			}
			return true;
		}
		x -= left();
		y -= top();
		if (x < 0 || x >= w() || y < 0)
			return false;
		if (y < 36) {
			if (selected != null)
				onClose();
			else if (x > w() - 110)
				editing = true;
			return true;
		}
		int i = (int) (y - 36) / 24;
		if (i >= rows()) {
			int k = (int) Math.round((x - 58) / 19);
			if (k >= 0 && k < COLORS.length && Math.abs(y - rows() * 24 - 51) < 9) {
				Modules.theme = k;
				Theme.accent(COLORS[k], true);
			}
		} else if (i + offset < total()) {
			if (selected == null) {
				Module m = Modules.ALL.get(i + offset);
				if ((right || x > w() - 36) && m.settings.stream().anyMatch(s -> !s.hidden)) {
					selected = m;
					previous = offset;
					offset = 0;
				} else
					m.toggle();
			} else {
				Setting<?> s = settings().get(i + offset);
				int dir = right ? -1 : 1;
				if (s instanceof BoolSetting b)
					b.toggle();
				if (s instanceof ModeSetting m) {
					m.cycle(dir);
					if (selected == Modules.SOUND)
						Modules.SOUND.preview(m);
				}
				if (s instanceof ColorSetting c)
					c.set((c.get() + dir * .05f + 1) % 1);
				if (s instanceof NumSetting n)
					n.set(n.get() + dir * n.step);
			}
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double a, double b) {
		if (drag != null)
			drag.moveTo((float) e.x() - dx, (float) e.y() - dy, width, height);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		drag = null;
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		if (editing) {
			Widget w = at(x, y);
			if (w != null)
				w.size.set(w.size.get() + Math.signum(v) * w.size.step);
		} else
			offset = Math.clamp(offset - (int) Math.signum(v), 0, Math.max(0, total() - rows()));
		return true;
	}

	@Override
	public void onClose() {
		if (editing) {
			editing = false;
			drag = null;
		} else if (selected != null) {
			selected = null;
			offset = previous;
		} else
			super.onClose();
	}

	@Override
	public void removed() {
		Modules.save();
	}
	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
