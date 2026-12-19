package dev.utya.client.modules;

import dev.utya.client.Modules;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.BoolSetting;
import dev.utya.client.setting.NumSetting;
import dev.utya.client.util.Anim;
import dev.utya.client.util.Font2D;
import dev.utya.client.util.Icons;
import dev.utya.client.util.Lang;
import dev.utya.client.util.Render2D;
import dev.utya.client.util.Theme;
import dev.utya.client.util.Toasts;
import dev.utya.client.util.Utya;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;

public class IslandPointer extends Module {
	private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
	private static final Pattern DESTROYED = Pattern.compile("destr|dismant|broke|break|разруш|слом|уничтож|сн[её]с", FLAGS);
	private static final Pattern ALL_BEDS = Pattern.compile("all beds|все кровати", FLAGS);
	private static final Pattern OWN_BED = Pattern.compile("your bed|ваш[уа] кроват|тво[юя] кроват", FLAGS);
	private static final Pattern ELIMINATED = Pattern.compile("eliminated|выбыл|команда .*(уничтожена|проиграла)", FLAGS);
	private static final Pattern TEAM = Pattern.compile("team|команд", FLAGS);
	private static final Pattern BEDWARS = Pattern.compile("bed ?wars|бед ?варс|кроват|[✔✓✘✖❤]", FLAGS);

	private final NumSetting width = add(new NumSetting("Толщина", 1.5, 0.5, 4, 0.5));
	private final NumSetting opacity = add(new NumSetting("Непрозрачность", 0.85, 0.2, 1, 0.05));
	private final BoolSetting labels = add(new BoolSetting("Подписи и дистанция", true));
	private final BoolSetting notify = add(new BoolSetting("Уведомления о кроватях", true));
	private final BoolSetting onlyBedWars = add(new BoolSetting("Только в Bed Wars", true));

	private final List<Island> islands = new ArrayList<>();
	private final List<float[]> placed = new ArrayList<>();
	private @Nullable ClientLevel level;
	private @Nullable Island own;
	private boolean inGame;
	private int timer;

	public IslandPointer() {
		super("Острова", "Линии от прицела к островам врагов. Гаснут, когда кровать сломана", Category.BEDWARS, Icons.PIN);
		enabled = true;
	}

	@Override
	public void tick() {
		if (mc.level != level) {
			level = mc.level;
			inGame = false;
			islands.clear();
			own = null;
		}
		if (level == null || mc.player == null || ++timer % 20 != 0) return;
		inGame = detectBedWars();
		if (!active()) return;
		scan();
		if (own == null) own = detectOwn();
	}

	public boolean inBedWars() {
		return inGame;
	}

	private boolean active() {
		return enabled && (inGame || !onlyBedWars.on());
	}

	private boolean detectBedWars() {
		Scoreboard board = level.getScoreboard();
		Objective sidebar = board.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (sidebar == null) return false;
		if (BEDWARS.matcher(sidebar.getDisplayName().getString()).find()) return true;
		return board.listPlayerScores(sidebar).stream().anyMatch(e -> BEDWARS.matcher(
			PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()), e.ownerName()).getString()).find());
	}

	private void scan() {
		ChunkPos center = mc.player.chunkPosition();
		int r = mc.options.getEffectiveRenderDistance();
		for (int cx = center.x() - r; cx <= center.x() + r; cx++) {
			for (int cz = center.z() - r; cz <= center.z() + r; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
				if (chunk == null) continue;
				LevelChunkSection[] sections = chunk.getSections();
				for (int i = 0; i < sections.length; i++) {
					if (sections[i].hasOnlyAir() || !sections[i].maybeHas(s -> s.getBlock() instanceof BedBlock)) continue;
					scanSection(sections[i], cx << 4, level.getSectionYFromSectionIndex(i) << 4, cz << 4);
				}
			}
		}
		for (Island island : islands) {
			if (island.alive && level.isLoaded(island.bed) && !(level.getBlockState(island.bed).getBlock() instanceof BedBlock)) island.kill();
		}
	}

	private void scanSection(LevelChunkSection section, int x0, int y0, int z0) {
		for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
			BlockState state = section.getBlockState(x, y, z);
			if (!(state.getBlock() instanceof BedBlock bed) || state.getValue(BedBlock.PART) != BedPart.HEAD) continue;
			BlockPos pos = new BlockPos(x0 + x, y0 + y, z0 + z);
			if (islands.stream().noneMatch(i -> i.bed.distSqr(pos) < 144)) islands.add(new Island(pos, BedTeam.of(bed.getColor())));
		}
	}

	private @Nullable Island detectOwn() {
		PlayerTeam team = mc.player.getTeam();
		boolean colored = islands.stream().map(i -> i.team).distinct().count() > 1;
		if (colored && team != null && team.getColor().isPresent()) {
			int rgb = team.getColor().get().rgb();
			return islands.stream().min((a, b) -> a.team.distance(rgb) - b.team.distance(rgb)).orElse(null);
		}
		return islands.stream().filter(i -> i.bed.distToCenterSqr(mc.player.position()) < 576).findFirst().orElse(null);
	}

	public void onChat(String text) {
		if (!active() && !Modules.LAST_LIFE.enabled) return;
		boolean bed = BedTeam.BED.matcher(text).find() && DESTROYED.matcher(text).find();
		boolean all = bed && ALL_BEDS.matcher(text).find(), ours = bed && OWN_BED.matcher(text).find();
		if (ours || all) Modules.LAST_LIFE.destroyed();
		if (!active() || islands.isEmpty()) return;
		if (all) {
			islands.forEach(Island::kill);
			return;
		}
		if (ours) {
			if (own != null) own.kill();
			if (notify.on()) Toasts.push(Utya.CRY, "Твою кровать сломали!", "Теперь без возрождений");
			return;
		}
		String word = bed ? BedTeam.colorNear(text, BedTeam.BED) : ELIMINATED.matcher(text).find() ? BedTeam.colorNear(text, TEAM) : null;
		if (word == null) return;
		for (Island island : islands) {
			if (!island.alive || !island.team.named(word)) continue;
			island.kill();
			if (bed && notify.on() && island != own) Toasts.push(Utya.LIKE, "Кровать сломана", Lang.tr("%s больше не возродятся").formatted(Lang.tr(island.team.title)));
		}
	}

	@Override
	public void hud(GuiGraphicsExtractor g) {
		if (mc.player == null || !active()) return;
		Vec3 mid = centroid();
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		placed.clear();
		for (Island island : islands) {
			float a = island.fade.update(island.alive ? 1 : 0, island.alive ? 0.1f : 0.06f);
			if (a < 0.01f || island == own) continue;
			Vec3 target = island.anchor(mid);
			float[] d = Render2D.project(target, cx, cy);
			float dx = d[0], dy = d[1], k = Math.min(1, Math.min((cx - 14) / Math.max(Math.abs(dx), 1e-3f), (dy > 0 ? cy - 46 : cy - 14) / Math.max(Math.abs(dy), 1e-3f)));
			dx *= k;
			dy *= k;
			float len = Mth.sqrt(dx * dx + dy * dy);
			if (len < 12) continue;
			int color = 0xFF000000 | island.team.rgb;
			Render2D.push(a * opacity.f());
			Render2D.line(g, cx + dx / len * 8, cy + dy / len * 8, cx + dx, cy + dy, width.f(), color);
			Render2D.circle(g, cx + dx, cy + dy, width.f() + 1.5f, color);
			Render2D.circle(g, cx + dx, cy + dy, width.f() * 0.5f + 0.5f, Theme.TEXT);
			if (labels.on()) label(g, island, cx + dx, cy + dy, (int) Math.sqrt(mc.player.distanceToSqr(target)));
			Render2D.pop();
		}
	}

	private void label(GuiGraphicsExtractor g, Island island, float x, float y, int distance) {
		String dist = Lang.tr("%d м").formatted(distance);
		float nw = Font2D.BOLD.width(island.team.title, 7), w = nw + Font2D.MEDIUM.width(dist, 7) + 21, h = 14;
		float lx = Math.clamp(x - w / 2, 2, g.guiWidth() - w - 2), ly = Math.min(y < 24 ? y + 7 : y - 21, g.guiHeight() - h - 2);
		for (int i = 0; i < placed.size(); i++) {
			float[] r = placed.get(i);
			if (lx < r[0] + r[2] && r[0] < lx + w && Math.abs(ly - r[1]) < h + 1) {
				ly = r[1] + h + 2;
				i = -1;
			}
		}
		placed.add(new float[] {lx, ly, w});
		Render2D.shadow(g, lx, ly + 1, w, h, 4, 0x4D000000);
		Render2D.roundRect(g, lx, ly, w, h, h / 2, Theme.WIDGET);
		Render2D.border(g, lx, ly, w, h, h / 2, Theme.BORDER);
		Render2D.circle(g, lx + 8, ly + h / 2, 2.5f, 0xFF000000 | island.team.rgb);
		Font2D.BOLD.draw(g, island.team.title, lx + 14, ly + h / 2, 7, Theme.TEXT);
		Font2D.MEDIUM.draw(g, dist, lx + 18 + nw, ly + h / 2, 7, Theme.MUTED);
	}

	private Vec3 centroid() {
		return islands.stream().map(i -> Vec3.atCenterOf(i.bed)).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / Math.max(1, islands.size()));
	}

	public int alive() {
		return active() ? (int) islands.stream().filter(i -> i.alive && i != own).count() : 0;
	}

	public List<Island> islands() {
		return active() ? islands : List.of();
	}

	public boolean isOwn(Island island) {
		return island == own;
	}

	public static final class Island {
		public final BlockPos bed;
		public final BedTeam team;
		public boolean alive = true;
		public long changed = System.currentTimeMillis();
		final Anim fade = new Anim(0);

		public Island(BlockPos bed, BedTeam team) {
			this.bed = bed;
			this.team = team;
		}

		void kill() {
			if (!alive) return;
			alive = false;
			changed = System.currentTimeMillis();
		}

		Vec3 anchor(Vec3 mid) {
			Vec3 c = Vec3.atCenterOf(bed), out = new Vec3(c.x - mid.x, 0, c.z - mid.z);
			return out.lengthSqr() < 1 ? c : c.add(out.normalize().scale(4));
		}
	}
}
