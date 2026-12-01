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

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

final class AetherCoreEntity extends BlockEntity {
    static final int MARK_TICKS = 48;
    static final int FOLD_TICKS = 12;
    private static final Direction[] NEIGHBORS = {Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST, Direction.UP, Direction.DOWN};

    private final Set<BlockPos> clearedOffsets = new HashSet<>();
    private BlockPos targetOffset;
    private Direction travelDirection;
    private ItemStack deposit = ItemStack.EMPTY;
    private boolean folding;
    private boolean hasAbsorbedStone;
    private long phaseStart;

    AetherCoreEntity(BlockPos pos, BlockState state) {
        super(ComputerUpload.AETHER_CORE_ENTITY.get(), pos, state);
    }

    BlockPos targetOffset() { return targetOffset; }
    Direction travelDirection() { return travelDirection; }
    boolean folding() { return folding; }
    long phaseStart() { return phaseStart; }

    boolean acceptsDeposit(ItemStack stack) {
        var aether = ComputerUpload.AETHER.get();
        return hasAbsorbedStone ? stack.is(aether) : aether.isMatter(stack);
    }

    void markStone(ServerLevel level, ItemStack offered) {
        if (targetOffset == null && selectNextStone(level)) {
            deposit = offered.split(1);
            startMark(level);
        }
    }

    private void startMark(ServerLevel level) {
        phaseStart = level.getGameTime();
        updateRail(level, true);
        level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    private boolean selectNextStone(ServerLevel level) {
        record Step(BlockPos offset, int distance) {}
        var frontier = new ArrayDeque<Step>();
        var visited = new HashSet<BlockPos>();
        frontier.add(new Step(BlockPos.ZERO, 0));
        visited.add(BlockPos.ZERO);
        while (!frontier.isEmpty()) {
            var from = frontier.removeFirst();
            if (from.distance() >= AetherCoreBlock.REACH) break;
            for (var side : NEIGHBORS) {
                var offset = from.offset().relative(side);
                if (!visited.add(offset)) continue;
                var pos = worldPosition.offset(offset);
                if (!level.isLoaded(pos)) continue;
                var state = level.getBlockState(pos);
                if (state.is(Blocks.STONE)) {
                    targetOffset = offset;
                    travelDirection = side;
                    return true;
                }
                if (state.isAir() && clearedOffsets.contains(offset)) {
                    frontier.addLast(new Step(offset, from.distance() + 1));
                }
            }
        }
        return false;
    }

    boolean marksIntactStone(Level level) {
        return targetOffset != null && !folding && !deposit.isEmpty()
                && level.getBlockState(worldPosition.offset(targetOffset)).is(Blocks.STONE);
    }

    ItemStack cancelDeposit(ServerLevel level) {
        var refund = deposit;
        waitForDeposit(level);
        return refund;
    }

    void advance(ServerLevel level) {
        if (targetOffset == null) return;
        BlockPos stone = worldPosition.offset(targetOffset);
        if (!folding && !level.getBlockState(stone).is(Blocks.STONE)) {
            if (selectNextStone(level)) startMark(level);
            else waitForDeposit(level);
            return;
        }
        long remaining = phaseStart + (folding ? FOLD_TICKS : MARK_TICKS) - level.getGameTime();
        if (remaining > 0) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), folding ? (int) remaining : 1);
            return;
        }
        if (!folding && level.removeBlock(stone, false)) {
            folding = true;
            phaseStart = level.getGameTime();
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.scheduleTick(worldPosition, getBlockState().getBlock(), FOLD_TICKS);
            return;
        }
        if (folding) {
            releaseFoldedStone(level);
            clearedOffsets.add(targetOffset);
            hasAbsorbedStone = true;
        }
        waitForDeposit(level);
    }

    private void waitForDeposit(ServerLevel level) {
        targetOffset = null;
        travelDirection = null;
        folding = false;
        deposit = ItemStack.EMPTY;
        updateRail(level, false);
    }

    void releaseFoldedStone(ServerLevel level) {
        if (!folding) return;
        var aether = ComputerUpload.AETHER.get();
        BlockPos stone = worldPosition.offset(targetOffset);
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
        var state = getBlockState();
        if (state.getValue(AetherCoreBlock.LIT) == active) {
            // Retargeting keeps the rail lit, but the client still needs the new seam.
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        } else {
            level.setBlock(worldPosition, state.setValue(AetherCoreBlock.LIT, active), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLongArray("cleared_offsets", clearedOffsets.stream().mapToLong(BlockPos::asLong).toArray());
        saveMark(tag, registries);
    }

    private void saveMark(CompoundTag tag, HolderLookup.Provider registries) {
        // NeoForge skips empty update packets. Send the waiting state to clear the client fold.
        tag.putBoolean("folding", folding);
        tag.putBoolean("has_absorbed_stone", hasAbsorbedStone);
        if (targetOffset != null) {
            if (!deposit.isEmpty()) tag.put("deposit", deposit.save(registries));
            tag.putString("target", travelDirection.getSerializedName());
            tag.putLong("target_offset", targetOffset.asLong());
            tag.putLong("phase_start", phaseStart);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        clearedOffsets.clear();
        for (long offset : tag.getLongArray("cleared_offsets")) clearedOffsets.add(BlockPos.of(offset));
        travelDirection = Direction.byName(tag.getString("target"));
        targetOffset = null;
        if (travelDirection != null) {
            // Earlier saves only marked adjacent stone and stored its direction.
            targetOffset = tag.contains("target_offset") ? BlockPos.of(tag.getLong("target_offset"))
                    : BlockPos.ZERO.relative(travelDirection);
        }
        folding = targetOffset != null && tag.getBoolean("folding");
        hasAbsorbedStone = tag.getBoolean("has_absorbed_stone");
        phaseStart = tag.getLong("phase_start");
        deposit = ItemStack.parseOptional(registries, tag.getCompound("deposit"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        saveMark(tag, registries);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
