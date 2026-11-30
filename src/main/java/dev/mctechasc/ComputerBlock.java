package dev.mctechasc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public class ComputerBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ComputerBlock> CODEC = simpleCodec(ComputerBlock::new);
    static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    ComputerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<ComputerBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        super.onRemove(state, level, pos, replacement, moving);
        if (level instanceof ServerLevel base && !replacement.is(this)) {
            if (state.getValue(POWERED)) {
                BaseLamp.retainLitLamps(base, pos);
            }
            updateCablePort(base, pos, state);
            Visits.computerRemoved(base, pos);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (level instanceof ServerLevel base) {
            if (!old.is(this)) {
                BaseLamp.reconnectLamps(base, pos);
                updateCablePort(base, pos, state);
            } else if (old.getValue(FACING) != state.getValue(FACING)) {
                updateCablePort(base, pos, old);
                updateCablePort(base, pos, state);
                BaseLamp.connectionChanged(base, pos);
            } else if (old.getValue(POWERED) != state.getValue(POWERED)) {
                BaseLamp.connectionChanged(base, pos);
            }
        }
    }

    private void updateCablePort(ServerLevel base, BlockPos pos, BlockState state) {
        BlockPos cable = pos.relative(state.getValue(FACING).getOpposite());
        if (base.getBlockState(cable).is(ComputerUpload.CABLE.get())) {
            CableBlock.routeChanged(base, cable);
        }
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction fromLamp) {
        if (state.getValue(POWERED) && level.getBlockState(pos.relative(fromLamp.getOpposite())).is(Blocks.REDSTONE_LAMP)) {
            return 15;
        }
        return 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                              BlockHitResult hit) {
        if (hit.getDirection() != state.getValue(FACING)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer visitor) {
            Visits.upload(visitor, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
