package dev.utya.client.module;

import dev.utya.client.util.Icons;

public enum Category {
	BEDWARS("Bed Wars", Icons.BED),
	COMBAT("Бой", Icons.SWORDS),
	UTIL("Утилиты", Icons.WRENCH),
	VISUAL("Визуал", Icons.EYE),
	WORLD("Мир", Icons.EARTH),
	WIDGETS("Виджеты", Icons.DASHBOARD);

	public final String title;
	public final char icon;

	Category(String title, char icon) {
		this.title = title;
		this.icon = icon;
	}
}
