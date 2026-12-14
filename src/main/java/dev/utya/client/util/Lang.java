package dev.utya.client.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;

public final class Lang {
	private static Map<String, String> map = Map.of();
	private static String code = "";

	public static String tr(String ru) {
		String now = Minecraft.getInstance().getLanguageManager().getSelected();
		if (!now.equals(code)) map = load(code = now);
		return map.getOrDefault(ru, ru);
	}

	public static String plural(int n, String forms) {
		String[] f = tr(forms).split("\\|");
		if (f.length < 3) return f[n == 1 ? 0 : f.length - 1];
		int a = n % 100, b = n % 10;
		return f[a / 10 == 1 || b == 0 || b >= 5 || b == 1 && n != 1 && code.startsWith("pl") ? 2 : b == 1 ? 0 : 1];
	}

	private static Map<String, String> load(String code) {
		Map<String, String> map = new HashMap<>();
		try (BufferedReader in = new BufferedReader(new InputStreamReader(Lang.class.getResourceAsStream("/assets/utya/i18n.tsv"), StandardCharsets.UTF_8))) {
			int i = List.of(in.readLine().split("\t")).indexOf(code.split("_")[0]), col = i < 0 ? 1 : i;
			in.lines().map(l -> l.split("\t", -1)).forEach(r -> map.put(r[0], r[col].isEmpty() ? r[1] : r[col]));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return map;
	}
}
