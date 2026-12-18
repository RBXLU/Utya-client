package dev.utya.client.util;

import net.minecraft.util.ARGB;

public final class Theme {
	public static final int PANEL = 0xFA11141B;
	public static final int SIDEBAR = 0xFF0D1016;
	public static final int CARD = 0xFF1A1E27;
	public static final int CARD_HOVER = 0xFF212732;
	public static final int ELEVATED = 0xFF272D39;
	public static final int FIELD = 0xFF10131A;
	public static final int BORDER = 0x1CFFFFFF;
	public static final int SHADOW = 0x99000000;
	public static final int WIDGET = 0xE010131B;
	public static final String[] NAMES = {"Утиная", "Небо", "Сакура", "Мята", "Лаванда", "Закат", "Свой цвет"};
	public static final int[] COLORS = {0xFFFFC83D, 0xFF5AB4FF, 0xFFFF8FC8, 0xFF5BE0B0, 0xFFA98BFF, 0xFFFF8A4C};
	public static int ACCENT = COLORS[0];
	public static int ON_ACCENT = 0xFF1A1405;
	public static final int TEXT = 0xFFF2F3F5;
	public static final int MUTED = 0xFFABB3C2;
	public static final int DIM = 0xFF858FA1;
	public static final int OFF = 0xFF343C4A;
	public static final int GOOD = 0xFF5BD68A;
	public static final int BAD = 0xFFFF6B6B;

	public static int highlight(float hover) {
		return ARGB.srgbLerp(hover * 0.22f, ACCENT, 0xFFFFFFFF);
	}

	public static void accent(int target, boolean instant) {
		ACCENT = instant ? target : ARGB.srgbLerp(0.4f, ACCENT, target);
		ON_ACCENT = ARGB.scaleRGB(ACCENT, 0.1f);
	}
}
