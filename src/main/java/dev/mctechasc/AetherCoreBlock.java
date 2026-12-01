package dev.mctechasc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class AetherCoreBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final int REACH = 8;
    private static final MapCodec<AetherCoreBlock> CODEC = simpleCodec(AetherCoreBlock::new);
    static final BooleanProperty LIT = BlockStateProperties.LIT;

    AetherCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<AetherCoreBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public AetherCoreEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AetherCoreEntity(pos, state);
    }

    public static boolean requiresFreshUse(Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof AetherCoreEntity core)) return false;
        var main = player.getMainHandItem();
        return core.acceptsForm(main) || core.acceptsForm(player.getOffhandItem())
                || (main.isEmpty() && core.marksIntactStone(level));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AetherCoreEntity core) || !core.acceptsForm(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server && !core.markStone(server, stack, player)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (player.getMainHandItem().isEmpty() && level.getBlockEntity(pos) instanceof AetherCoreEntity core
                && core.marksIntactStone(level)) {
            if (level instanceof ServerLevel server) {
                core.cancelDeposit(server);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof AetherCoreEntity core) {
            core.advance(level);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof AetherCoreEntity core) {
            core.onBroken(server);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
