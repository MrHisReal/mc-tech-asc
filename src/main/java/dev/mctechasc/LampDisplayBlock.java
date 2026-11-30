package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class LampDisplayBlock extends Block implements EntityBlock {
    private static final VoxelShape FRAME = Block.box(13, 1, 0, 16, 15, 16);

    LampDisplayBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FRAME;
    }

    @Override
    public LampDisplayEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LampDisplayEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                              BlockHitResult hit) {
        if (level.isClientSide && level.getBlockEntity(pos) instanceof LampDisplayEntity display) {
            LampDisplayScreen.open(display);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
