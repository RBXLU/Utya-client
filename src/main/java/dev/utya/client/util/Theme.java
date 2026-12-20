package dev.utya.client.util;

import net.minecraft.util.ARGB;

public final class Theme {
	public static final int PANEL = 0xF5111216;
	public static final int SIDEBAR = 0xFF0C0D10;
	public static final int CARD = 0xFF17191E;
	public static final int CARD_HOVER = 0xFF1C1F25;
	public static final int ELEVATED = 0xFF22252C;
	public static final int FIELD = 0xFF15171B;
	public static final int BORDER = 0x14FFFFFF;
	public static final int SHADOW = 0x99000000;
	public static final int WIDGET = 0xD9111216;
	public static final String[] NAMES = {"Утиная", "Небо", "Сакура", "Мята", "Лаванда", "Закат", "Свой цвет"};
	public static final int[] COLORS = {0xFFFFC83D, 0xFF5AB4FF, 0xFFFF8FC8, 0xFF5BE0B0, 0xFFA98BFF, 0xFFFF8A4C};
	public static int ACCENT = COLORS[0];
	public static int ON_ACCENT = 0xFF1A1405;
	public static final int TEXT = 0xFFF2F3F5;
	public static final int MUTED = 0xFFA6ADB8;
	public static final int DIM = 0xFF747B88;
	public static final int OFF = 0xFF2A2E36;
	public static final int GOOD = 0xFF5BD68A;
	public static final int BAD = 0xFFFF6B6B;

	public static void accent(int target, boolean instant) {
		ACCENT = instant ? target : ARGB.srgbLerp(0.4f, ACCENT, target);
		ON_ACCENT = ARGB.scaleRGB(ACCENT, 0.1f);
	}
}
