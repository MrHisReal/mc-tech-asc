package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;

final class AetherCoreEntity extends BlockEntity {
    static final int MARK_TICKS = 48;
    static final int FOLD_TICKS = 12;
    private static final Direction[] NEIGHBORS = {Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST, Direction.UP, Direction.DOWN};

    record Target(BlockPos offset, Direction direction) {}

    private long[] legacyClearedOffsets = {};
    @Nullable private Target target;
    private ItemStack deposit = ItemStack.EMPTY;
    @Nullable private UUID depositor;
    private boolean folding;
    private boolean markInvalidated;
    private boolean hasAbsorbedStone;
    private long phaseStart;

    AetherCoreEntity(BlockPos pos, BlockState state) {
        super(ComputerUpload.AETHER_CORE_ENTITY.get(), pos, state);
    }

    @Nullable Target target() { return target; }
    boolean folding() { return folding; }
    long phaseStart() { return phaseStart; }

    boolean acceptsForm(ItemStack stack) {
        var aether = ComputerUpload.AETHER.get();
        return hasAbsorbedStone ? stack.is(aether) : aether.isMatter(stack);
    }

    boolean markStone(ServerLevel level, ItemStack offered, Player player) {
        if (target != null) return false;
        var next = findStone(level, null);
        if (next == null) return false;
        deposit = offered.split(1);
        depositor = player.getUUID();
        startMark(level, next);
        return true;
    }

    private void startMark(ServerLevel level, Target target) {
        releaseMark(level);
        AetherCoreRoutes.get(level).reserve(worldPosition.offset(target.offset()), this);
        this.target = target;
        markInvalidated = false;
        phaseStart = level.getGameTime();
        updateRail(level, true);
        level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    // Keep an existing mark if any eligible route still reaches it. Otherwise use the first stone in route order.
    @Nullable
    private Target findStone(ServerLevel level, @Nullable BlockPos preferred) {
        record Step(BlockPos offset, int distance) {}
        var frontier = new ArrayDeque<Step>();
        var visited = new HashSet<BlockPos>();
        frontier.add(new Step(BlockPos.ZERO, 0));
        visited.add(BlockPos.ZERO);
        Target first = null;
        var routes = restorePassages(level);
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
                    if (routes.available(pos, this)) {
                        if (preferred == null || offset.equals(preferred)) return new Target(offset, side);
                        if (first == null) first = new Target(offset, side);
                    }
                } else if (!state.isAir() || !routes.belongsTo(pos, worldPosition)) {
                    continue;
                }
                frontier.addLast(new Step(offset, from.distance() + 1));
            }
        }
        return first;
    }

    boolean marksIntactStone(Level level) {
        if (target == null || folding || markInvalidated || deposit.isEmpty()) return false;
        var stone = worldPosition.offset(target.offset());
        return level.isLoaded(stone) && level.getBlockState(stone).is(Blocks.STONE)
                && (!(level instanceof ServerLevel server) || AetherCoreRoutes.get(server).available(stone, this));
    }

    void cancelDeposit(ServerLevel level) {
        refundDeposit(level);
        waitForDeposit(level);
    }

    private void refundDeposit(ServerLevel level) {
        if (deposit.isEmpty()) return;
        var owner = depositor == null ? null : level.getServer().getPlayerList().getPlayer(depositor);
        if (owner != null && owner.isAlive()) {
            if (owner.getMainHandItem().isEmpty()) {
                owner.setItemInHand(InteractionHand.MAIN_HAND, deposit);
                return;
            }
            var inventory = owner.getInventory();
            if (inventory.getFreeSlot() >= 0 || inventory.getSlotWithRemainingSpace(deposit) >= 0) {
                inventory.placeItemBackInInventory(deposit);
                return;
            }
        }
        var refund = itemAt(level, worldPosition.above(), 0, deposit);
        if (depositor != null) {
            refund.setTarget(depositor);
            refund.setUnlimitedLifetime();
            refund.setNoGravity(true);
        }
        level.addFreshEntity(refund);
    }

    void invalidateMark(ServerLevel level) {
        markInvalidated = true;
        level.blockEntityChanged(worldPosition);
    }

    void advance(ServerLevel level) {
        if (target == null) return;
        long remaining = phaseStart + (folding ? FOLD_TICKS : MARK_TICKS) - level.getGameTime();
        if (folding) {
            if (remaining > 0) {
                level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) remaining);
                return;
            }
            releaseFoldedStone(level);
            hasAbsorbedStone = true;
            waitForDeposit(level);
            return;
        }

        var stone = worldPosition.offset(target.offset());
        boolean intact = !markInvalidated && level.isLoaded(stone) && level.getBlockState(stone).is(Blocks.STONE)
                && AetherCoreRoutes.get(level).reserve(stone, this);
        if (intact && remaining > 0) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
            return;
        }

        var next = findStone(level, intact ? target.offset() : null);
        if (next != null && (!intact || !next.offset().equals(target.offset()))) {
            startMark(level, next);
            return;
        }
        releaseMark(level);
        if (next == null || !level.removeBlock(stone, false)) {
            if (!deposit.isEmpty()) level.addFreshEntity(itemAt(level, worldPosition.above(), 0, deposit));
            waitForDeposit(level);
            return;
        }

        folding = true;
        if (level.isEmptyBlock(stone)) AetherCoreRoutes.get(level).record(stone, worldPosition);
        phaseStart = level.getGameTime();
        level.blockEntityChanged(worldPosition);
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        level.scheduleTick(worldPosition, getBlockState().getBlock(), FOLD_TICKS);
    }

    private void waitForDeposit(ServerLevel level) {
        releaseMark(level);
        target = null;
        markInvalidated = false;
        folding = false;
        deposit = ItemStack.EMPTY;
        depositor = null;
        updateRail(level, false);
    }

    private void releaseMark(ServerLevel level) {
        if (target != null && !folding) AetherCoreRoutes.get(level).release(worldPosition.offset(target.offset()), this);
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel server) releaseMark(server);
        super.setRemoved();
    }

    void onBroken(ServerLevel level) {
        if (folding) releaseFoldedStone(level);
        else refundDeposit(level);
        AetherCoreRoutes.get(level).removeCore(worldPosition);
    }

    private void releaseFoldedStone(ServerLevel level) {
        BlockPos stone = worldPosition.offset(target.offset());
        releaseOutput(level, stone, -0.13, AetherForm.MATTER.stack(1));
        releaseOutput(level, stone, 0.13, AetherForm.LIQUID.stack(1));
    }

    private static void releaseOutput(ServerLevel level, BlockPos stone, double offset, ItemStack stack) {
        var item = itemAt(level, stone, offset, stack);
        item.setNoGravity(true);
        level.addFreshEntity(item);
    }

    private static ItemEntity itemAt(ServerLevel level, BlockPos stone, double offset, ItemStack stack) {
        var item = new ItemEntity(level, stone.getX() + 0.5 + offset, stone.getY() + 0.1, stone.getZ() + 0.5,
                stack, 0, 0, 0);
        item.setDefaultPickUpDelay();
        return item;
    }

    private void updateRail(ServerLevel level, boolean active) {
        // The Core has no comparator output. Dirty its chunk without probing beyond the marked stone.
        level.blockEntityChanged(worldPosition);
        var state = getBlockState();
        if (state.getValue(AetherCoreBlock.LIT) == active) {
            // Retargeting keeps the rail lit, but the client still needs the new seam.
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        } else {
            // Lighting the rail changes neither block shape nor redstone power.
            level.setBlock(worldPosition, state.setValue(AetherCoreBlock.LIT, active),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (legacyClearedOffsets.length > 0) tag.putLongArray("cleared_offsets", legacyClearedOffsets);
        tag.putBoolean("world_footprints", true);
        if (depositor != null) tag.putUUID("depositor", depositor);
        if (markInvalidated) tag.putBoolean("mark_invalidated", true);
        saveMark(tag, registries);
    }

    private void saveMark(CompoundTag tag, HolderLookup.Provider registries) {
        // NeoForge skips empty update packets. Send the waiting state to clear the client fold.
        tag.putBoolean("folding", folding);
        tag.putBoolean("has_absorbed_stone", hasAbsorbedStone);
        if (target != null) {
            if (!deposit.isEmpty()) tag.put("deposit", deposit.save(registries));
            tag.putString("target", target.direction().getSerializedName());
            tag.putLong("target_offset", target.offset().asLong());
            tag.putLong("phase_start", phaseStart);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        legacyClearedOffsets = tag.getLongArray("cleared_offsets");
        var direction = Direction.byName(tag.getString("target"));
        target = null;
        if (direction != null) {
            // Earlier saves only marked adjacent stone and stored its direction.
            var offset = tag.contains("target_offset") ? BlockPos.of(tag.getLong("target_offset"))
                    : BlockPos.ZERO.relative(direction);
            target = new Target(offset, direction);
        }
        folding = target != null && tag.getBoolean("folding");
        markInvalidated = tag.getBoolean("mark_invalidated");
        if (folding && !tag.getBoolean("world_footprints")) {
            legacyClearedOffsets = Arrays.copyOf(legacyClearedOffsets, legacyClearedOffsets.length + 1);
            legacyClearedOffsets[legacyClearedOffsets.length - 1] = target.offset().asLong();
        }
        hasAbsorbedStone = tag.getBoolean("has_absorbed_stone");
        phaseStart = tag.getLong("phase_start");
        deposit = ItemStack.parseOptional(registries, tag.getCompound("deposit"));
        depositor = tag.hasUUID("depositor") ? tag.getUUID("depositor") : null;
        if (level instanceof ServerLevel server && legacyClearedOffsets.length > 0) restorePassages(server);
    }

    private AetherCoreRoutes restorePassages(ServerLevel server) {
        var routes = AetherCoreRoutes.get(server);
        if (legacyClearedOffsets.length > 0) {
            for (long offset : legacyClearedOffsets) {
                var pos = worldPosition.offset(BlockPos.of(offset));
                if (!server.isLoaded(pos) || server.isEmptyBlock(pos)) routes.record(pos, worldPosition);
            }
            legacyClearedOffsets = new long[0];
            server.blockEntityChanged(worldPosition);
        }
        return routes;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!(level instanceof ServerLevel server)) return;
        var routes = restorePassages(server);
        if (target != null && !folding && !routes.reserve(worldPosition.offset(target.offset()), this)) {
            // Another loaded Core may have marked this stone while this placement was unloaded.
            advance(server);
        }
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
