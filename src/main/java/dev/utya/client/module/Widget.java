package dev.utya.client.module;

import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.HudFade;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public abstract class Widget extends Module {
	public final NumSetting x, y;
	public final NumSetting size = add(new NumSetting("Размер", 1, 0.6, 1.6, 0.05));
	private final HudFade appear = new HudFade();
	private float localWidth, localHeight, alpha;
	private boolean lastPreview;
	public float left, top, width, height;

	protected Widget(String name, String description, char icon, double x, double y) {
		this(name, description, Category.WIDGETS, icon, x, y);
	}

	protected Widget(String name, String description, Category category, char icon, double x, double y) {
		super(name, description, category, icon);
		this.x = hidden(new NumSetting("x", x, 0, 1, 0.0001));
		this.y = hidden(new NumSetting("y", y, 0, 1, 0.0001));
	}

	private NumSetting hidden(NumSetting setting) {
		setting.hidden = true;
		return add(setting);
	}

	public boolean shown() {
		return appear.shown();
	}

	protected boolean visible() {
		return true;
	}

	protected abstract float w(boolean preview);

	protected abstract float h(boolean preview);

	protected abstract void render(GuiGraphicsExtractor g, float w, float h, boolean preview);

	public void draw(GuiGraphicsExtractor g, boolean preview) {
		boolean underTab = !preview && mc.options.keyPlayerList.isDown() && top < g.guiHeight() * 0.4f && Math.abs(left + width / 2 - g.guiWidth() / 2f) < g.guiWidth() * 0.3f;
		boolean active = enabled && !underTab && (preview || mc.player != null && visible());
		alpha = appear.update(active, System.nanoTime());
		if (alpha < 0.001f || !active && lastPreview != preview) return;
		if (active) {
			localWidth = w(preview);
			localHeight = h(preview);
			lastPreview = preview;
		}
		float s = size.f(), w = localWidth, h = localHeight;
		width = w * s;
		height = h * s;
		left = x.f() * (g.guiWidth() - width);
		top = y.f() * (g.guiHeight() - height);
		float pop = s * (0.96f + 0.04f * alpha);
		g.pose().pushMatrix();
		g.pose().translate(left + width / 2, top + height / 2 + (1 - alpha) * 3 * s);
		g.pose().scale(pop, pop);
		g.pose().translate(-w / 2, -h / 2);
		Render2D.push(alpha);
		render(g, w, h, preview);
		Render2D.pop();
		g.pose().popMatrix();
	}

	protected void item(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
		if (stack.isEmpty()) return;
		if (alpha >= 0.999f) {
			g.item(stack, x, y);
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x + 8, y + 8);
		g.pose().scale(alpha, alpha);
		g.item(stack, -8, -8);
		g.pose().popMatrix();
	}

	public void moveTo(float left, float top, int screenW, int screenH) {
		x.set((double) (screenW > width ? Math.clamp(left / (screenW - width), 0, 1) : 0));
		y.set((double) (screenH > height ? Math.clamp(top / (screenH - height), 0, 1) : 0));
	}

	protected static void previewIcon(GuiGraphicsExtractor g, String path, float x, float y, float size) {
		Render2D.image(g, Identifier.withDefaultNamespace("textures/" + path + ".png"), x, y, size, size, 0, 0, 16, 16, 16, 16, 0xFFFFFFFF);
	}

	protected static void panel(GuiGraphicsExtractor g, float w, float h) {
		Render2D.shadow(g, 0, 1, w, h, 6, 0x59000000);
		Render2D.roundRect(g, 0, 0, w, h, 7, Theme.WIDGET);
		Render2D.border(g, 0, 0, w, h, 7, Theme.BORDER);
	}
}
