package dev.xorclient.module.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xorclient.XorClientClient;
import dev.xorclient.gui.Icon;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

public final class Highlights extends Module {
	private static final Logger LOGGER = LoggerFactory.getLogger("xorclient");
	private static final int OUTLINE_COLOR = 0xFF34D399;
	private static final int FILL_COLOR = 0x4034D399;

	private static boolean renderingBroken;
	private static boolean reported;

	public Highlights() {
		super("Highlights", "Highlights the hitbox of the player you are looking at with an outline and a fill.",
				ModuleTab.WORLD);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public Icon getIcon() {
		return Icon.GLOBE;
	}

	/**
	 * Registers the world render hook that draws the highlight.
	 */
	public static void registerRenderer() {
		WorldRenderEvents.AFTER_ENTITIES.register(Highlights::renderHighlight);
	}

	private static void renderHighlight(WorldRenderContext context) {
		if (renderingBroken) {
			return;
		}
		try {
			Minecraft client = Minecraft.getInstance();
			if (client == null || client.level == null || client.player == null) {
				return;
			}
			ModuleManager manager = XorClientClient.getModuleManager();
			if (manager == null) {
				return;
			}
			Highlights module = manager.getModule(Highlights.class);
			if (module == null || !module.isEnabled()) {
				return;
			}
			if (!(client.hitResult instanceof EntityHitResult hit)) {
				return;
			}
			Entity entity = hit.getEntity();
			if (!(entity instanceof Player target) || target == client.player) {
				return;
			}
			PoseStack matrices = context.matrices();
			if (matrices == null) {
				return;
			}

			// The box comes from the Hitbox module, so its width, height and targets apply.
			// It is built fresh every frame and moved to the interpolated position, the
			// outline and the fill both use it.
			float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			AABB box = Hitbox.effectiveBox(target);
			Vec3 position = target.getPosition(partialTick);
			AABB drawn = box.move(position.x - target.getX(), position.y - target.getY(),
					position.z - target.getZ());

			Camera camera = client.gameRenderer.getMainCamera();
			Vec3 cameraPosition = camera.position();
			MultiBufferSource consumers = context.consumers();
			matrices.pushPose();
			try {
				matrices.translate(-cameraPosition.x, -cameraPosition.y, -cameraPosition.z);
				VertexConsumer lines = consumers.getBuffer(RenderTypes.lines());
				ShapeRenderer.renderShape(matrices, lines, Shapes.create(drawn), 0.0, 0.0, 0.0, OUTLINE_COLOR, 1.0f);
				VertexConsumer fill = consumers.getBuffer(RenderTypes.debugFilledBox());
				drawFilledBox(matrices, fill, drawn, FILL_COLOR);
			} finally {
				matrices.popPose();
			}
		} catch (Throwable throwable) {
			renderingBroken = true;
			if (!reported) {
				reported = true;
				LOGGER.error("XOR Client could not draw the highlights", throwable);
			}
		}
	}

	/**
	 * Draws the six faces of a box. Every face is emitted twice with opposite winding, the
	 * renderer drops the one that faces away, so the box is always filled.
	 */
	private static void drawFilledBox(PoseStack matrices, VertexConsumer consumer, AABB box, int color) {
		float x1 = (float) box.minX;
		float y1 = (float) box.minY;
		float z1 = (float) box.minZ;
		float x2 = (float) box.maxX;
		float y2 = (float) box.maxY;
		float z2 = (float) box.maxZ;
		quad(consumer, matrices, x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1, color);
		quad(consumer, matrices, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, color);
		quad(consumer, matrices, x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2, color);
		quad(consumer, matrices, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, color);
		quad(consumer, matrices, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, color);
		quad(consumer, matrices, x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z1, color);
		quad(consumer, matrices, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, color);
		quad(consumer, matrices, x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1, color);
		quad(consumer, matrices, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, color);
		quad(consumer, matrices, x1, y1, z1, x1, y1, z2, x2, y1, z2, x2, y1, z1, color);
		quad(consumer, matrices, x1, y2, z1, x2, y2, z1, x2, y1, z1, x1, y1, z1, color);
		quad(consumer, matrices, x1, y2, z1, x1, y1, z1, x2, y1, z1, x2, y2, z1, color);
	}

	private static void quad(VertexConsumer consumer, PoseStack matrices, float x1, float y1, float z1,
			float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, int color) {
		consumer.addVertex(matrices.last(), x1, y1, z1).setColor(color);
		consumer.addVertex(matrices.last(), x2, y2, z2).setColor(color);
		consumer.addVertex(matrices.last(), x3, y3, z3).setColor(color);
		consumer.addVertex(matrices.last(), x4, y4, z4).setColor(color);
	}
}
