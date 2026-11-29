package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;

final class BaseLamp {
    static BlockPos lever(BlockPos entry) {
        return entry.north(6).east(4).above();
    }

    static void leverChanged(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel interior) || interior.dimension() != Visits.INTERIOR
                || (event.getVanillaEvent() != GameEvent.BLOCK_ACTIVATE
                    && event.getVanillaEvent() != GameEvent.BLOCK_DEACTIVATE)) {
            return;
        }
        BlockPos pos = BlockPos.containing(event.getEventPosition());
        BlockState state = interior.getBlockState(pos);
        if (!state.is(Blocks.LEVER)) {
            return;
        }
        for (ServerPlayer visitor : interior.players()) {
            CompoundTag visit = Visits.data(visitor);
            if (visit == null || !pos.equals(lever(BlockPos.of(visit.getLong("room"))))) {
                continue;
            }
            ServerLevel base = Visits.base(visitor, visit);
            if (base == null) {
                return;
            }
            BlockPos computer = BlockPos.of(visit.getLong("computer"));
            BlockState controls = base.getBlockState(computer);
            if (controls.is(ComputerUpload.COMPUTER.get())) {
                base.setBlockAndUpdate(computer, controls.setValue(ComputerBlock.POWERED, state.getValue(LeverBlock.POWERED)));
            }
            return;
        }
    }
}
