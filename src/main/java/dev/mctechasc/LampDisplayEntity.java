package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class LampDisplayEntity extends BlockEntity {
    private LampReadout readout = new LampReadout(false, null);

    LampDisplayEntity(BlockPos pos, BlockState state) {
        super(ComputerUpload.LAMP_DISPLAY_ENTITY.get(), pos, state);
    }

    public LampReadout readout() {
        return readout;
    }

    void update(LampReadout reading) {
        if (!reading.equals(readout)) {
            readout = reading;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("powered", readout.powered());
        if (readout.connected()) {
            tag.put("offset", NbtUtils.writeBlockPos(readout.offset()));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readout = new LampReadout(tag.getBoolean("powered"), NbtUtils.readBlockPos(tag, "offset").orElse(null));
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
