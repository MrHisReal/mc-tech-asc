package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class AetherCoreEntity extends BlockEntity {
    static final int MARK_TICKS = 48;
    static final int FOLD_TICKS = 12;
    private static final Direction[] NEIGHBORS = {Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST, Direction.UP, Direction.DOWN};

    private Direction target;
    private ItemStack deposit = ItemStack.EMPTY;
    private boolean folding;
    private boolean hasAbsorbedStone;
    private long phaseStart;

    AetherCoreEntity(BlockPos pos, BlockState state) {
        super(ComputerUpload.AETHER_CORE_ENTITY.get(), pos, state);
    }

    Direction target() { return target; }
    boolean folding() { return folding; }
    long phaseStart() { return phaseStart; }

    boolean acceptsDeposit(ItemStack stack) {
        var aether = ComputerUpload.AETHER.get();
        return hasAbsorbedStone ? stack.is(aether) : aether.isMatter(stack);
    }

    void markStone(ServerLevel level, ItemStack offered) {
        if (target != null) return;
        for (Direction side : NEIGHBORS) {
            if (level.getBlockState(worldPosition.relative(side)).is(Blocks.STONE)) {
                target = side;
                deposit = offered.split(1);
                phaseStart = level.getGameTime();
                updateRail(level, true);
                level.scheduleTick(worldPosition, getBlockState().getBlock(), MARK_TICKS);
                return;
            }
        }
    }

    boolean marksIntactStone(Level level) {
        return target != null && !folding && !deposit.isEmpty()
                && level.getBlockState(worldPosition.relative(target)).is(Blocks.STONE);
    }

    ItemStack cancelDeposit(ServerLevel level) {
        target = null;
        var refund = deposit;
        deposit = ItemStack.EMPTY;
        updateRail(level, false);
        return refund;
    }

    void advance(ServerLevel level) {
        if (target == null) return;
        long remaining = phaseStart + (folding ? FOLD_TICKS : MARK_TICKS) - level.getGameTime();
        if (remaining > 0) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) remaining);
            return;
        }
        BlockPos stone = worldPosition.relative(target);
        if (!folding && level.getBlockState(stone).is(Blocks.STONE) && level.removeBlock(stone, false)) {
            folding = true;
            phaseStart = level.getGameTime();
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.scheduleTick(worldPosition, getBlockState().getBlock(), FOLD_TICKS);
            return;
        }
        if (folding) {
            releaseFoldedStone(level);
            hasAbsorbedStone = true;
        }
        target = null;
        folding = false;
        deposit = ItemStack.EMPTY;
        updateRail(level, false);
    }

    void releaseFoldedStone(ServerLevel level) {
        if (!folding) return;
        var aether = ComputerUpload.AETHER.get();
        BlockPos stone = worldPosition.relative(target);
        drop(level, stone, -0.13, aether.getDefaultInstance());
        drop(level, stone, 0.13, aether.liquid());
    }

    private static void drop(ServerLevel level, BlockPos stone, double offset, ItemStack stack) {
        var item = new ItemEntity(level, stone.getX() + 0.5 + offset, stone.getY() + 0.1, stone.getZ() + 0.5,
                stack, 0, 0.04, 0);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    private void updateRail(ServerLevel level, boolean active) {
        setChanged();
        level.setBlock(worldPosition, getBlockState().setValue(AetherCoreBlock.LIT, active), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // NeoForge skips empty update packets. Send the waiting state to clear the client fold.
        tag.putBoolean("folding", folding);
        tag.putBoolean("has_absorbed_stone", hasAbsorbedStone);
        if (target != null) {
            if (!deposit.isEmpty()) tag.put("deposit", deposit.save(registries));
            tag.putString("target", target.getSerializedName());
            tag.putLong("phase_start", phaseStart);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        target = Direction.byName(tag.getString("target"));
        folding = target != null && tag.getBoolean("folding");
        hasAbsorbedStone = tag.getBoolean("has_absorbed_stone");
        phaseStart = tag.getLong("phase_start");
        deposit = ItemStack.parseOptional(registries, tag.getCompound("deposit"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
