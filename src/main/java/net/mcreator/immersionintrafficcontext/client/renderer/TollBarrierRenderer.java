package net.mcreator.immersionintrafficcontext.client.renderer;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.mcreator.immersionintrafficcontext.block.TollBarrierBlock;
import net.mcreator.immersionintrafficcontext.block.entity.TollBarrierBlockEntity;
import net.mcreator.immersionintrafficcontext.init.ImmersionInTrafficContextModBlockEntities;
import net.mcreator.immersionintrafficcontext.ImmersionInTrafficContextMod;

/**
 * Draws the 3.5 blocks long barrier arm as a standalone OBJ model and rotates it around its hinge.
 * The post itself is a regular block state model, so only the arm has to be animated here.
 */
@EventBusSubscriber(Dist.CLIENT)
public class TollBarrierRenderer implements BlockEntityRenderer<TollBarrierBlockEntity> {
	public static final ResourceLocation ARM_MODEL_ID = ResourceLocation.fromNamespaceAndPath(ImmersionInTrafficContextMod.MODID, "block/toll_barrier_arm");
	public static final ModelResourceLocation ARM_MODEL = ModelResourceLocation.standalone(ARM_MODEL_ID);
	/** Hinge position inside the block, in blocks. Must match the geometry of toll_barrier_arm.obj. */
	private static final float PIVOT_X = 11.5F / 16.0F;
	private static final float PIVOT_Y = 26.0F / 16.0F;
	private static final float PIVOT_Z = 8.0F / 16.0F;
	private static final float MAX_ANGLE = 90.0F;

	public TollBarrierRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(TollBarrierBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
		BlockState state = blockEntity.getBlockState();
		boolean open = state.getValue(TollBarrierBlock.OPEN);
		float target = open ? 1.0F : 0.0F;
		// the progress lives on the block entity: one renderer instance is shared by every barrier
		float progress = blockEntity.getAnimationProgress();
		if (progress < 0.0F)
			progress = 0.0F; // freshly loaded: start from the lowered position and swing up
		// frame smoothing, gives a smooth swing in both directions
		progress += (target - progress) * 0.22F;
		if (Math.abs(target - progress) < 0.002F)
			progress = target;
		blockEntity.setAnimationProgress(progress);

		BakedModel model = Minecraft.getInstance().getModelManager().getModel(ARM_MODEL);
		if (model == null || model == Minecraft.getInstance().getModelManager().getMissingModel())
			return;

		float yRotation = switch (state.getValue(TollBarrierBlock.FACING)) {
			case SOUTH -> 90.0F;
			case WEST -> 180.0F;
			case NORTH -> 270.0F;
			default -> 0.0F;
		};

		poseStack.pushPose();
		// match the block state rotation, which happens around the centre of the block
		poseStack.translate(0.5D, 0.0D, 0.5D);
		poseStack.mulPose(Axis.YP.rotationDegrees(-yRotation));
		poseStack.translate(-0.5D, 0.0D, -0.5D);
		// move the origin to the hinge, the arm model is authored around it
		poseStack.translate(PIVOT_X, PIVOT_Y, PIVOT_Z);
		// the OBJ arm is authored 3.5 blocks long; stretch it to the configured length
		double length = blockEntity.getArmLength();
		float scale = (float) (length / TollBarrierBlock.DEFAULT_ARM_LENGTH);
		poseStack.scale(scale, 1.0F, 1.0F);
		poseStack.mulPose(Axis.ZP.rotationDegrees(MAX_ANGLE * progress));
		Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(poseStack.last(), bufferSource.getBuffer(RenderType.solid()), state, model, 1.0F, 1.0F, 1.0F, packedLight, packedOverlay,
				ModelData.EMPTY, RenderType.solid());
		poseStack.popPose();
	}

	@SubscribeEvent
	public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
		event.register(ARM_MODEL);
	}

	@SubscribeEvent
	public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(ImmersionInTrafficContextModBlockEntities.TOLL_BARRIER.get(), TollBarrierRenderer::new);
	}
}
