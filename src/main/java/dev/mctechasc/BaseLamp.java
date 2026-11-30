package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;

public final class BaseLamp {
    public static final BooleanProperty RETAINED = BooleanProperty.create("mctechasc_retained");

    static void retainLitLamps(ServerLevel base, BlockPos computer) {
        for (Direction side : Direction.values()) {
            BlockPos pos = computer.relative(side);
            BlockState lamp = base.getBlockState(pos);
            if (lamp.is(Blocks.REDSTONE_LAMP) && lamp.getValue(RedstoneLampBlock.LIT)) {
                base.setBlock(pos, lamp.setValue(RETAINED, true), Block.UPDATE_CLIENTS);
            }
        }
    }

    static void reconnectLamps(ServerLevel base, BlockPos computer) {
        for (Direction side : Direction.values()) {
            BlockPos pos = computer.relative(side);
            BlockState lamp = base.getBlockState(pos);
            if (lamp.is(Blocks.REDSTONE_LAMP) && lamp.getValue(RETAINED)) {
                base.setBlock(pos, lamp.setValue(RETAINED, false)
                        .setValue(RedstoneLampBlock.LIT, base.hasNeighborSignal(pos)), Block.UPDATE_CLIENTS);
            }
        }
    }

    static BlockPos lever(BlockPos entry) {
        return entry.north(6).east(4).above();
    }

    static void connectionChanged(ServerLevel base, BlockPos computer) {
        ServerLevel interior = base.getServer().getLevel(Visits.INTERIOR);
        if (interior == null) {
            return;
        }
        for (ServerPlayer visitor : interior.players()) {
            CompoundTag visit = Visits.visitTo(visitor, base, computer);
            if (visit != null) {
                refreshControls(interior, Visits.entry(visit), base, computer);
                return;
            }
        }
    }

    static void refreshControls(ServerLevel interior, BlockPos entry, ServerLevel base, BlockPos computer) {
        BlockPos pos = lever(entry);
        BlockState lever = interior.getBlockState(pos);
        boolean powered = base.getBlockState(computer).getValue(ComputerBlock.POWERED);
        if (lever.is(Blocks.LEVER) && lever.getValue(LeverBlock.POWERED) != powered) {
            interior.setBlockAndUpdate(pos, lever.setValue(LeverBlock.POWERED, powered));
        }
        if (interior.getBlockEntity(pos.above()) instanceof SignBlockEntity) {
            interior.setBlockAndUpdate(pos.above(), ComputerUpload.LAMP_DISPLAY.get().defaultBlockState());
        }
        if (interior.getBlockEntity(pos.above()) instanceof LampDisplayEntity display) {
            BlockPos lamp = CableBlock.lamp(base, computer);
            display.update(new LampReadout(powered, lamp == null ? null : lamp.subtract(computer)));
        }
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
            if (visit == null || !pos.equals(lever(Visits.entry(visit)))) {
                continue;
            }
            ServerLevel base = Visits.base(visitor, visit);
            if (base == null) {
                return;
            }
            BlockPos computer = Visits.computer(visit);
            BlockState controls = base.getBlockState(computer);
            if (controls.is(ComputerUpload.COMPUTER.get())) {
                base.setBlockAndUpdate(computer, controls.setValue(ComputerBlock.POWERED, state.getValue(LeverBlock.POWERED)));
                reconnectLamps(base, computer);
                BlockPos lamp = CableBlock.lamp(base, computer);
                if (lamp != null) {
                    CableBlock.updateLamp(base, lamp, computer);
                }
            }
            return;
        }
    }
}
