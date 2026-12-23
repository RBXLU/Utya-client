package dev.utya.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.utya.client.Modules;
import dev.utya.client.Online;
import dev.utya.client.UtyaClient;
import dev.utya.client.module.Category;
import dev.utya.client.module.Module;
import dev.utya.client.setting.ModeSetting;
import dev.utya.client.util.Icons;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public class Cosmetics extends Module {
	private static final List<String> CODES = List.of("crown", "halo", "ears", "hat", "horns");
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(UtyaClient.ID, "textures/cosmetics.png");
	private static final float[][][] PARTS = {
		{{0, -5, -10.5f, -5, 10, 3, 1}, {0, -5, -10.5f, 4, 10, 3, 1}, {0, -5, -10.5f, -4, 1, 3, 8, 1}, {0, -5, -12.5f, -5, 1, 2, 1, 1}, {0, -5, -12.5f, 4, 1, 2, 1, 1},
			{0, -5, -12.5f, -0.5f, 1, 2, 1, 1}, {0, -1, -13.5f, -5, 2, 3, 1}, {0, -1, -13.5f, 4, 2, 3, 1}, {1, -1, -9.75f, -5.5f, 2, 1.5f, 0.5f}, {1, -5.5f, -9.75f, -1, 0.5f, 1.5f, 2, 1}},
		{{2, -5, -0.5f, -5, 10, 1, 1}, {2, -5, -0.5f, 4, 10, 1, 1}, {2, -5, -0.5f, -4, 1, 1, 8, 1}},
		{{4, -4, -9.5f, -2, 3.5f, 1.5f, 1, 1}, {4, -3.5f, -11, -2, 2.5f, 1.5f, 1, 1}, {4, -3, -12, -2, 1.5f, 1, 1, 1}, {5, -3.25f, -10.5f, -2.25f, 2, 1.5f, 0.5f, 1}},
		{{3, -5.5f, -9, -5.5f, 11, 1, 11}, {3, -3.5f, -15, -3.5f, 7, 6, 7}, {1, -3.75f, -10.5f, -3.75f, 7.5f, 1.5f, 7.5f}},
		{{6, -4, -9.5f, -2.5f, 2, 1.5f, 2, 1}, {6, -5, -11, -2.25f, 1.5f, 2, 1.5f, 1}, {7, -5.5f, -12.5f, -2, 1, 1.5f, 1, 1}}};

	public final ModeSetting style = add(new ModeSetting("Шапка", "Корона", "Нимб", "Ушки", "Цилиндр", "Рожки"));

	public Cosmetics() {
		super("Косметика", "Корона, нимб, ушки, цилиндр или рожки. Видят все с Utya Client и включённой меткой", Category.VISUAL, Icons.CROWN);
	}

	public String code() {
		return enabled ? CODES.get(style.index()) : "";
	}

	public int of(UUID id) {
		return CODES.indexOf(mc.player != null && id.equals(mc.player.getUUID()) ? code() : Online.cosmetic(id));
	}

	public static class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
		private final List<Model> models = IntStream.range(0, PARTS.length).mapToObj(Model::new).toList();

		public Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
			super(parent);
		}

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
			int i = state.isInvisible || mc.level == null || !(mc.level.getEntity(state.id) instanceof Player p) ? -1 : Modules.COSMETICS.of(p.getUUID());
			if (i >= 0) out.submitModel(models.get(i), state, pose, RenderTypes.entityCutoutNoCull(TEXTURE), i == 1 ? LightTexture.FULL_BRIGHT : light, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor, null);
		}
	}

	private static class Model extends PlayerModel {
		private final ModelPart part;
		private final boolean halo;

		Model(int i) {
			super(root(i), false);
			part = head.getChild("utya");
			halo = i == 1;
		}

		@Override
		public void setupAnim(AvatarRenderState state) {
			super.setupAnim(state);
			part.xScale = part.yScale = part.zScale = state.headEquipment.isEmpty() ? 1 : 1.125f;
			if (halo) part.yRot = state.ageInTicks * 0.05f;
		}

		private static ModelPart root(int i) {
			MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
			CubeListBuilder cubes = CubeListBuilder.create();
			for (float[] r : PARTS[i]) {
				cubes.texOffs(0, (int) r[0] * 16).addBox(r[1], r[2], r[3], r[4], r[5], r[6]);
				if (r.length > 7) cubes.texOffs(0, (int) r[0] * 16).addBox(-r[1] - r[4], r[2], r[3], r[4], r[5], r[6]);
			}
			mesh.getRoot().clearRecursively().getChild("head").addOrReplaceChild("utya", cubes, i == 1 ? PartPose.offset(0, -12, 0) : PartPose.ZERO);
			return LayerDefinition.create(mesh, 64, 128).bakeRoot();
		}
	}
}
