package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Assigns a separate interior to each computer address, including across base dimensions. */
final class RoomDirectory extends SavedData {
    private static final Factory<RoomDirectory> FACTORY = new Factory<>(RoomDirectory::new,
            (tag, registries) -> new RoomDirectory(tag.getCompound("rooms")));
    private final CompoundTag rooms;

    private RoomDirectory() {
        this(new CompoundTag());
    }

    private RoomDirectory(CompoundTag rooms) {
        this.rooms = rooms;
    }

    static BlockPos entry(ServerLevel interior, ServerLevel base, BlockPos computer) {
        RoomDirectory directory = interior.getDataStorage().computeIfAbsent(FACTORY, "mctechasc_rooms");
        String address = base.dimension().location() + "/" + computer.asLong();
        if (directory.rooms.contains(address)) {
            return BlockPos.of(directory.rooms.getLong(address));
        }
        int index = directory.rooms.size();
        BlockPos entry = new BlockPos(4 + (index % 4096) * 64, 64, 12 + (index / 4096) * 64);
        Interior.build(interior, entry);
        directory.rooms.putLong(address, entry.asLong());
        directory.setDirty();
        return entry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("rooms", rooms);
        return tag;
    }
}
