package dev.utya.client.modules;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

public enum BedTeam {
	WHITE(DyeColor.WHITE, "Белые", 0xF5F5F5, "white", "бел"),
	ORANGE(DyeColor.ORANGE, "Оранжевые", 0xFF9A3C, "orange", "оранж"),
	MAGENTA(DyeColor.MAGENTA, "Пурпурные", 0xE26DE0, "magenta", "пурпур|малинов"),
	LIGHT_BLUE(DyeColor.LIGHT_BLUE, "Голубые", 0x6CCBFF, "light ?blue|aqua", "голуб|светло-?син"),
	YELLOW(DyeColor.YELLOW, "Жёлтые", 0xFFE15C, "yellow", "ж[её]лт"),
	LIME(DyeColor.LIME, "Зелёные", 0x8BE04A, "lime|green", "лайм|салат|зел[её]н"),
	PINK(DyeColor.PINK, "Розовые", 0xFF8FC0, "pink", "розов"),
	GRAY(DyeColor.GRAY, "Серые", 0x9AA0A6, "(?<!light )gr[ae]y", "(?<!светло-)сер(?!в)"),
	LIGHT_GRAY(DyeColor.LIGHT_GRAY, "Светло-серые", 0xC8C8C8, "light ?gr[ae]y", "светло-?сер"),
	CYAN(DyeColor.CYAN, "Бирюзовые", 0x3CD6D6, "cyan|aqua", "бирюз|аква|голуб"),
	PURPLE(DyeColor.PURPLE, "Фиолетовые", 0xA86CFF, "purple", "фиолет"),
	BLUE(DyeColor.BLUE, "Синие", 0x5A7DFF, "(?<!light )blue", "(?<!светло-)син"),
	BROWN(DyeColor.BROWN, "Коричневые", 0xB07A4F, "brown", "коричн"),
	GREEN(DyeColor.GREEN, "Зелёные", 0x4CAF50, "green", "зел[её]н"),
	RED(DyeColor.RED, "Красные", 0xFF5A5A, "red", "красн"),
	BLACK(DyeColor.BLACK, "Чёрные", 0x555555, "black", "ч[её]рн");

	private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
	public static final Pattern BED = Pattern.compile("(?<!\\p{L})bed(?!\\p{L})|кроват", FLAGS);

	public final DyeColor dye;
	public final String title;
	public final int rgb;
	private final Pattern pattern;

	BedTeam(DyeColor dye, String title, int rgb, String en, String ru) {
		this.dye = dye;
		this.title = title;
		this.rgb = rgb;
		this.pattern = Pattern.compile("(?<!\\p{L})(?:(?:" + en + ")(?!\\p{L})|" + ru + ")", FLAGS);
	}

	public static BedTeam of(DyeColor dye) {
		return values()[dye.ordinal()];
	}

	public static @Nullable String colorNear(String text, Pattern anchor) {
		Matcher bed = anchor.matcher(text);
		String best = null;
		int gap = Integer.MAX_VALUE;
		while (bed.find()) {
			for (BedTeam t : values()) {
				Matcher m = t.pattern.matcher(text);
				while (m.find()) {
					int d = m.start() >= bed.end() ? m.start() - bed.end() : Math.max(0, bed.start() - m.end());
					if (d < gap) {
						gap = d;
						best = text.substring(m.start(), Math.min(text.length(), m.start() + 16));
					}
				}
			}
		}
		return best;
	}

	public boolean named(String word) {
		return pattern.matcher(word).lookingAt();
	}

	public int distance(int color) {
		int dr = (rgb >> 16 & 255) - (color >> 16 & 255), dg = (rgb >> 8 & 255) - (color >> 8 & 255), db = (rgb & 255) - (color & 255);
		return dr * dr + dg * dg + db * db;
	}
}
