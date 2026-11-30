package dev.mctechasc;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class CableBlock extends Block {
    CableBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    static BlockPos lamp(BlockGetter level, BlockPos computer) {
        BlockState controls = level.getBlockState(computer);
        if (!controls.is(ComputerUpload.COMPUTER.get())) {
            return null;
        }
        Direction back = controls.getValue(ComputerBlock.FACING).getOpposite();
        BlockPos end = otherEnd(level, computer, computer.relative(back));
        return end != null && level.getBlockState(end).is(Blocks.REDSTONE_LAMP) ? end : null;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction towardCable) {
        BlockPos lamp = pos.relative(towardCable.getOpposite());
        if (!level.getBlockState(lamp).is(Blocks.REDSTONE_LAMP)) {
            return 0;
        }
        BlockPos computer = otherEnd(level, lamp, pos);
        if (computer == null) {
            return 0;
        }
        BlockState controls = level.getBlockState(computer);
        return controls.is(ComputerUpload.COMPUTER.get()) && controls.getValue(ComputerBlock.POWERED) ? 15 : 0;
    }

    // Walk from either endpoint. One way forward at each segment excludes branches and loops.
    @Nullable
    private static BlockPos otherEnd(BlockGetter level, BlockPos previous, BlockPos cable) {
        if (!level.getBlockState(cable).is(ComputerUpload.CABLE.get())) {
            return null;
        }
        while (true) {
            BlockPos next = null;
            for (Direction side : Direction.values()) {
                BlockPos neighbor = cable.relative(side);
                if (neighbor.equals(previous)) {
                    continue;
                }
                BlockState state = level.getBlockState(neighbor);
                boolean port = state.is(ComputerUpload.COMPUTER.get()) && state.getValue(ComputerBlock.FACING) == side;
                if (port || state.is(Blocks.REDSTONE_LAMP) || state.is(ComputerUpload.CABLE.get())) {
                    if (next != null) {
                        return null;
                    }
                    next = neighbor;
                }
            }
            if (next == null || !level.getBlockState(next).is(ComputerUpload.CABLE.get())) {
                return next;
            }
            previous = cable;
            cable = next;
        }
    }
}
