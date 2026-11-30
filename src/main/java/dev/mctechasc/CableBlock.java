package dev.mctechasc;

import java.util.ArrayDeque;
import java.util.HashSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class CableBlock extends Block {
    CableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (level instanceof ServerLevel base && !old.is(this)) {
            routeChanged(base, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        super.onRemove(state, level, pos, replacement, moving);
        if (level instanceof ServerLevel base && !replacement.is(this)) {
            routeChanged(base, pos);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block source, BlockPos sourcePos, boolean moving) {
        super.neighborChanged(state, level, pos, source, sourcePos, moving);
        if (level instanceof ServerLevel base && (source == Blocks.REDSTONE_LAMP || base.getBlockState(sourcePos).is(Blocks.REDSTONE_LAMP))) {
            routeChanged(base, pos);
        }
    }

    // Start at the edit so both halves of a cut receive the update.
    static void routeChanged(ServerLevel base, BlockPos edit) {
        var pending = new ArrayDeque<BlockPos>();
        var visited = new HashSet<BlockPos>();
        pending.add(edit);
        visited.add(edit);
        while (!pending.isEmpty()) {
            BlockPos segment = pending.remove();
            for (Direction side : Direction.values()) {
                BlockPos neighbor = segment.relative(side);
                if (!visited.add(neighbor)) {
                    continue;
                }
                BlockState state = base.getBlockState(neighbor);
                if (state.is(ComputerUpload.CABLE.get())) {
                    pending.add(neighbor);
                } else if (state.is(Blocks.REDSTONE_LAMP)) {
                    updateLamp(base, neighbor, segment);
                } else if (state.is(ComputerUpload.COMPUTER.get())) {
                    BaseLamp.connectionChanged(base, neighbor);
                }
            }
        }
    }

    static void updateLamp(ServerLevel base, BlockPos lamp, BlockPos source) {
        BlockState state = base.getBlockState(lamp);
        if (state.getValue(BaseLamp.RETAINED)) {
            for (Direction side : Direction.values()) {
                if (controller(base, lamp, lamp.relative(side)) != null) {
                    base.setBlock(lamp, state.setValue(BaseLamp.RETAINED, false), Block.UPDATE_CLIENTS);
                    break;
                }
            }
        }
        base.neighborChanged(lamp, ComputerUpload.CABLE.get(), source);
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
        BlockState controls = controller(level, lamp, pos);
        return controls != null && controls.getValue(ComputerBlock.POWERED) ? 15 : 0;
    }

    @Nullable
    private static BlockState controller(BlockGetter level, BlockPos lamp, BlockPos cable) {
        BlockPos computer = otherEnd(level, lamp, cable);
        if (computer == null) {
            return null;
        }
        BlockState controls = level.getBlockState(computer);
        return controls.is(ComputerUpload.COMPUTER.get()) ? controls : null;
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
