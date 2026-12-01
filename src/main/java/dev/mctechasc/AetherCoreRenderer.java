package dev.mctechasc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ComputerUpload.ID, value = Dist.CLIENT)
final class AetherCoreRenderer implements BlockEntityRenderer<AetherCoreEntity> {
    private static final RenderType MINT = RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(
            ComputerUpload.ID, "textures/block/aether_core_mint.png"));
    private final BlockRenderDispatcher blocks;

    AetherCoreRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    @SubscribeEvent
    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ComputerUpload.AETHER_CORE_ENTITY.get(), AetherCoreRenderer::new);
    }

    @Override
    public AABB getRenderBoundingBox(AetherCoreEntity core) {
        var bounds = new AABB(core.getBlockPos());
        var mark = core.target();
        if (mark == null) return bounds;
        var offset = mark.offset();
        return bounds.expandTowards(offset.getX(), offset.getY(), offset.getZ()).inflate(0.01);
    }

    @Override
    public void render(AetherCoreEntity core, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        var mark = core.target();
        var level = core.getLevel();
        if (mark == null || level == null) return;
        var offset = mark.offset();
        var target = core.getBlockPos().offset(offset);
        float age = (level.getGameTime() - core.phaseStart()) + partialTick;
        pose.pushPose();
        pose.translate(offset.getX(), offset.getY(), offset.getZ());
        if (core.folding()) {
            renderFold(pose, buffers, LevelRenderer.getLightColor(level, target), overlay,
                    Mth.clamp(age / AetherCoreEntity.FOLD_TICKS, 0, 1));
        } else if (level.getBlockState(target).is(Blocks.STONE)) {
            var side = mark.direction();
            var front = core.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            var face = exposedFace(level, target, side, front);
            // A tunnel can expose just the face looking back down the cleared passage.
            var travel = face.getAxis() != side.getAxis() ? side
                    : face.getAxis().isVertical() ? front : face.getClockWise();
            renderSeam(pose, buffers.getBuffer(MINT), travel, face, Mth.clamp(age / 10, 0, 1));
        }
        pose.popPose();
    }

    private void renderFold(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float progress) {
        // The upper ledges tuck inward first. All three settle at the foot of the original stone.
        float height = (1 - progress * 0.94F) / 3;
        for (int ledge = 0; ledge < 3; ledge++) {
            float width = 1 - progress * (0.53F + ledge * 0.12F);
            pose.pushPose();
            pose.translate((1 - width) / 2, ledge * height, (1 - width) / 2);
            pose.scale(width, height, width);
            blocks.renderSingleBlock(Blocks.STONE.defaultBlockState(), pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    private static Direction exposedFace(Level level, BlockPos stone, Direction side, Direction front) {
        Direction preferred = side.getAxis() == front.getAxis() ? Direction.UP : front;
        if (!level.getBlockState(stone.relative(preferred)).canOcclude()) return preferred;
        for (Direction face : Direction.values()) {
            if (face.getAxis() != side.getAxis() && !level.getBlockState(stone.relative(face)).canOcclude()) {
                return face;
            }
        }
        if (!level.getBlockState(stone.relative(side.getOpposite())).canOcclude()) return side.getOpposite();
        return preferred;
    }

    private static void renderSeam(PoseStack pose, VertexConsumer vertices, Direction side, Direction face, float progress) {
        Direction rise;
        if (side.getAxis() == Direction.Axis.Y) rise = face.getClockWise();
        else if (face.getAxis() == Direction.Axis.Y) rise = side.getClockWise();
        else rise = Direction.UP;

        // On this face, local +X travels away from the Core and local +Y is the seam's step.
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(new Matrix4f(
                side.getStepX(), side.getStepY(), side.getStepZ(), 0,
                rise.getStepX(), rise.getStepY(), rise.getStepZ(), 0,
                -face.getStepX(), -face.getStepY(), -face.getStepZ(), 0,
                0, 0, 0, 1));
        float travel = progress * 1.5F;
        steppedStripe(pose, vertices, travel);
        // Turn the corner onto the end face, visible when looking straight down the route.
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        strip(pose, vertices, -0.5F, 0.34F, -0.5F + Mth.clamp(travel - 1.12F, 0, 0.38F), 0.39F);
    }

    private static void steppedStripe(PoseStack pose, VertexConsumer vertices, float travel) {
        strip(pose, vertices, -0.5F, 0.22F, -0.5F + Math.min(travel, 0.52F), 0.27F);
        strip(pose, vertices, -0.03F, 0.27F, 0.02F, 0.27F + Mth.clamp(travel - 0.52F, 0, 0.12F));
        strip(pose, vertices, 0.02F, 0.34F, 0.02F + Mth.clamp(travel - 0.64F, 0, 0.48F), 0.39F);
    }

    private static void strip(PoseStack pose, VertexConsumer vertices, float x0, float y0, float x1, float y1) {
        if (x1 <= x0 || y1 <= y0) return;
        vertex(pose, vertices, x1, y0);
        vertex(pose, vertices, x0, y0);
        vertex(pose, vertices, x0, y1);
        vertex(pose, vertices, x1, y1);
    }

    private static void vertex(PoseStack pose, VertexConsumer vertices, float x, float y) {
        vertices.addVertex(pose.last(), x, y, -0.502F).setColor(-1).setUv(0.5F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 0, -1);
    }
}
