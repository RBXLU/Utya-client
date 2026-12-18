package dev.utya.client.util;

public final class NameMask {
	public static volatile String name, alias;

	public static String apply(String text) {
		String n = name;
		return n == null || text == null || !text.contains(n) ? text : text.replace(n, alias);
	}
}
