package dev.mctechasc;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.CompositeModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

@EventBusSubscriber(modid = ComputerUpload.ID, value = Dist.CLIENT)
final class CableModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<List<BakedModel>> PARTS = new ModelProperty<>();
    private final CompositeModel.Baked pieces;

    private CableModel(CompositeModel.Baked pieces) {
        super(pieces.getPart("core_z"));
        this.pieces = pieces;
    }

    @SubscribeEvent
    static void bake(ModelEvent.ModifyBakingResult event) {
        var id = BlockModelShaper.stateToModelLocation(ComputerUpload.CABLE.get().defaultBlockState());
        event.getModels().computeIfPresent(id, (key, model) ->
                model instanceof CompositeModel.Baked pieces ? new CableModel(pieces) : model);
    }

    // Read the neighbors at mesh-build time so saved cables need no state migration.
    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        var parts = new ArrayList<BakedModel>();
        int[] counts = new int[3];
        int connections = 0;
        Direction.Axis coreAxis = Direction.Axis.Z;
        for (Direction side : Direction.values()) {
            var link = CableBlock.connection(level.getBlockState(pos.relative(side)), side);
            if (link == CableBlock.Connection.NONE) {
                continue;
            }
            connections++;
            parts.add(pieces.getPart(side.getName()));
            if (link == CableBlock.Connection.SOCKET) {
                parts.add(pieces.getPart(side.getName() + "_collar"));
            }
            var axis = side.getAxis();
            if (++counts[axis.ordinal()] > counts[coreAxis.ordinal()]) {
                coreAxis = axis;
            }
        }
        // With no through axis, contact art would be visible on the outside of an intact turn.
        boolean needsJacket = connections > 1 && counts[coreAxis.ordinal()] == 1;
        parts.add(pieces.getPart(needsJacket ? "junction" : "core_" + coreAxis.getName()));
        return data.derive().with(PARTS, parts).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                    ModelData data, @Nullable RenderType renderType) {
        var parts = data.get(PARTS);
        if (parts == null) {
            return super.getQuads(state, side, random, data, renderType);
        }
        var quads = new ArrayList<BakedQuad>();
        for (var part : parts) {
            quads.addAll(part.getQuads(state, side, random, data, renderType));
        }
        return quads;
    }
}
