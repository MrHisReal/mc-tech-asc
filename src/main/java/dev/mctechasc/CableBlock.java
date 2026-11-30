package dev.mctechasc;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class CableBlock extends Block {
    private static final VoxelShape CORE = box(5, 5, 5, 11, 11, 11);
    private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Direction.class);
    private static final Map<Direction, VoxelShape> SOCKETS = new EnumMap<>(Direction.class);
    static {
        for (Direction side : Direction.values()) {
            ARMS.put(side, along(side, 0, 5, 5));
            SOCKETS.put(side, Shapes.or(ARMS.get(side), along(side, 1, 3, 4)));
        }
    }

    CableBlock(Properties properties) {
        super(properties.dynamicShape().noOcclusion());
    }

    private static VoxelShape along(Direction side, int start, int end, int inset) {
        int low = side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? start : 16 - end;
        int high = side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? end : 16 - start;
        return switch (side.getAxis()) {
            case X -> box(low, inset, inset, high, 16 - inset, 16 - inset);
            case Y -> box(inset, low, inset, 16 - inset, high, 16 - inset);
            case Z -> box(inset, inset, low, 16 - inset, 16 - inset, high);
        };
    }

    enum Connection { NONE, JACKET, SOCKET }

    static Connection connection(BlockState neighbor, Direction side) {
        if (neighbor.is(ComputerUpload.COMPUTER.get()) && neighbor.getValue(ComputerBlock.FACING) == side) {
            return Connection.SOCKET;
        }
        return neighbor.is(ComputerUpload.CABLE.get()) || neighbor.is(Blocks.REDSTONE_LAMP)
                ? Connection.JACKET : Connection.NONE;
    }

    // Lighting workers can query a chunk before its neighbors are available.
    // Every arrangement of the narrow jacket leaves a path for light.
    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    // Cables in existing builds can carry dust and other face-mounted blocks.
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        for (Direction side : Direction.values()) {
            shape = switch (connection(level.getBlockState(pos.relative(side)), side)) {
                case JACKET -> Shapes.or(shape, ARMS.get(side));
                case SOCKET -> Shapes.or(shape, SOCKETS.get(side));
                case NONE -> shape;
            };
        }
        return shape;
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
                if (connection(state, side) != Connection.NONE) {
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
