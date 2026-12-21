from pathlib import Path
import json, re, shutil, sys, subprocess, os

os.chdir(Path(__file__).resolve().parents[1])
v = "1.21.11"
api = "0.141.7+1.21.11"
out = Path("build/ports") / v
out.mkdir(parents=True, exist_ok=True)
src = Path("src/main")
pkg = Path("java/dev/utya/client")
dest = out / src / pkg
if dest.exists():
    shutil.rmtree(dest)


def put(p, data):
    p.parent.mkdir(exist_ok=True, parents=True)
    p.write_text(data)


for f in ["settings.gradle", "LICENSE", "THIRD_PARTY_NOTICES.md"]:
    shutil.copy(f, out)
prop = Path("gradle.properties").read_text()
for key, val in [("minecraft_version", v), ("fabric_api_version", api)]:
    prop = re.sub("(?m)^" + key + "=.*", key + "=" + val, prop)
put(out / "gradle.properties", re.sub("(?m)^version=.*", "version=0.1.0-preview.1+mc" + v, prop))
gradle = Path("build.gradle").read_text()
gradle = (
    gradle.replace("fabric-loom'", "fabric-loom-remap'")
    .replace('implementation "', 'modImplementation "')
    .replace("dependencies {", "dependencies {\n\tmappings loom.officialMojangMappings()")
    .replace("release = 25", "release = 21")
)
put(
    out / "build.gradle",
    gradle + "\nprocessResources { from('../../../src/main/resources') { include 'assets/**' } }\n",
)
meta = json.loads((src / "resources/fabric.mod.json").read_text())
meta.pop("mixins")
meta["version"] = "0.1.0-preview.1+mc" + v
meta["name"] = "Utya Client Preview"
meta["depends"].update(minecraft=v, java=">=21")
put(out / src / "resources/fabric.mod.json", json.dumps(meta, indent=2))
modules = "Crosshair DeathPoint Aura Trails JumpCircles DuckParade KillEffect HitParticles Ambient AdaptiveEffects Companion HitSound Hitmarker ToggleSounds Focus HealthPulse ItemWear BlockAlert LowArmor BagAlert".split()
widgets = "Effects Island LastLife Frame Info Keys Resources Bank Timer Armor Compass Inventory Target ModuleList".split()
util = "Fx EffectBudget Ribbons RibbonStrip DuckMesh Font2D Render2D Anim Clicks HudFade Icons Lang Rules SessionClock Target Theme Toasts Utya".split()
files = [
    f
    for f in (src / pkg).rglob("*.java")
    if f.parent.name in ["module", "setting"]
    or f.parent.name == "modules"
    and f.stem in modules
    or f.parent.name == "widgets"
    and f.stem.removesuffix("Widget") in widgets
    or f.parent.name == "util"
    and f.stem in util
]
files.extend(Path("ports").rglob("*.java"))
for path in files:
    s = path.read_text()
    name = path.stem
    if name == "IslandWidget":
        s = "\n".join(line for line in s.splitlines() if "Tps" not in line and "tps" not in line)
    if name == "EffectsWidget":
        s = s.replace("gui.Hud;", "gui.Gui;").replace("Hud.getMobEffectSprite", "Gui.getMobEffectSprite")
    if name == "DeathPoint":
        s = s.replace(
            "if (!enabled || mc.player == null)",
            "if (!enabled || mc.player == null || dev.utya.client.util.Rules.strict())",
        ).replace("if (point == null", "if (dev.utya.client.util.Rules.strict() || point == null")
    if name == "InfoWidget":
        s = "\n".join(line for line in s.splitlines() if "beds" not in line)
    # Оставляем правый нижний угол для брони, а центр под прицелом для цели.
    if name == "FrameWidget":
        s = s.replace("Icons.CHART, 0.98, 0.65", "Icons.CHART, 0.98, 0.32")
    if name == "TargetWidget":
        s = s.replace("Icons.FACE, 0.92, 0.66", "Icons.FACE, 0.50, 0.69")
        s = s.replace("PlayerFaceExtractor.extractRenderState", "PlayerFaceRenderer.draw").replace(
            "PlayerFaceExtractor", "PlayerFaceRenderer"
        )
    if name == "Ribbons":
        s = re.sub("import net.fabricmc.fabric.api.client.rendering.v1.level.*;", "", s)
        s = s.replace(
            "import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;",
            "import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;",
        )
        s = re.sub(".*private static final RenderStateDataKey.*", "", s)
        s = (
            s[: s.index("		LevelExtractionEvents")]
            + """		WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null || Modules.FOCUS.hidesAmbient()) return;
			Ribbons frame = new Ribbons(mc.gameRenderer.getMainCamera().position());
			float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
			Modules.AURA.extract(frame, partial);
			Modules.TRAILS.extract(frame, partial);
			Modules.JUMP.extract(frame, partial);
			Modules.PARADE.extract(frame, partial);
			if (!frame.lines.isEmpty() || !frame.ducks.isEmpty())
				frame.render(ctx.matrices().last(), ctx.consumers().getBuffer(RenderTypes.debugQuads()));
		});
	}

"""
            + s[s.index("	public Vec3 eye") :]
        )
    if name == "Fx":
        s = s.replace("state.level.QuadParticleRenderState", "state.QuadParticleRenderState").replace(
            "getLightCoords", "getLightColor"
        )
    if name == "Render2D":
        s = re.sub(
            "import .*?(GpuDevice|GpuFormat|FilterMode|ExternalTextureProvider|TextureResources);", "", s
        )
        s = (
            s[: s.index("		Camera cam =")]
            + """		Vec3 point = Minecraft.getInstance().gameRenderer.projectPointToScreen(target);
		return new float[] {(float)point.x * cx, (float)-point.y * cy};
	}

"""
            + s[s.index("	public static void sprite") :]
        )
        s = (
            s[: s.index("		GpuDevice device")]
            + """		var texture = new net.minecraft.client.renderer.texture.DynamicTexture(id::toString, w, h, true);
		Minecraft.getInstance().getTextureManager().register(id, texture);
		return texture.getTexture();
	}

"""
            + s[s.index("	private static Identifier shadowTexture") :]
        )
        s = s.replace(
            "image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture)",
            "RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image)",
        )
    if name == "Font2D":
        s = s.replace(" | FreeType.FT_LOAD_TARGET_LIGHT", "").replace(
            "image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture, 0, 0, x, y)",
            "RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image, 0, 0, x, y, w+2, h+2, 0, 0)",
        )
    if name == "HitParticles":
        s = re.sub(".*private final BoolSetting hideVanilla.*", "", s)
        s = re.sub("public boolean hides.*?\n\t}", "", s, flags=re.S)
    s = s.replace(
        "net.minecraft.client.gui.GuiPipeline", "net.minecraft.client.renderer.RenderPipelines"
    ).replace("GuiPipeline.TEXTURED", "RenderPipelines.GUI_TEXTURED")
    s = s.replace(
        "com.mojang.renderpearl.api.textures.GpuTexture", "com.mojang.blaze3d.textures.GpuTexture"
    )
    s = (
        s.replace("EntityTypes", "EntityType")
        .replace("mc.gameRenderer.mainCamera()", "mc.gameRenderer.getMainCamera()")
        .replace("mc.gui.screen()", "mc.screen")
    )
    for expr in ["event", "HitSound.QUACK", "active ? ON : OFF", "SoundEvents.NOTE_BLOCK_PLING"]:
        s = s.replace("forUI(" + expr + ",", "forUI((" + expr + ").value(),")
    s = s.replace("import org.jspecify.annotations.Nullable;", "").replace("@Nullable ", "")
    s = (
        s.replace("GuiGraphicsExtractor", "GuiGraphics")
        .replace("extractRenderState(", "render(")
        .replace("g.item(", "g.renderItem(")
        .replace("g.text(", "g.drawString(")
        .replace("clientboundPlay()", "playS2C()")
        .replace("client.keymapping.v1.KeyMappingHelper", "client.keybinding.v1.KeyBindingHelper")
        .replace("KeyMappingHelper.registerKeyMapping", "KeyBindingHelper.registerKeyBinding")
    )
    put(dest / path.relative_to("ports" if path.parts[0] == "ports" else src / pkg), s)
if "--generate" not in sys.argv:
    subprocess.run(
        [
            "bash",
            "gradlew",
            "-p",
            str(out),
            "--max-workers=2",
            "--console=plain",
            *(sys.argv[1:] or ["build"]),
        ],
        check=True,
    )
