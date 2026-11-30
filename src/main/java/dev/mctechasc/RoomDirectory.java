package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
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
        if (directory.rooms.contains(address, Tag.TAG_COMPOUND)) {
            return BlockPos.of(directory.rooms.getCompound(address).getLong("entry"));
        }
        BlockPos entry;
        if (directory.rooms.contains(address, Tag.TAG_LONG)) {
            // Early scaffold rooms stored only a position. Rebuild them in place.
            entry = BlockPos.of(directory.rooms.getLong(address));
        } else {
            int index = directory.rooms.size();
            entry = new BlockPos(4 + (index % 4096) * 64, 64, 12 + (index / 4096) * 64);
        }
        Interior.build(interior, entry);
        CompoundTag room = new CompoundTag();
        room.putLong("entry", entry.asLong());
        directory.rooms.put(address, room);
        directory.setDirty();
        return entry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("rooms", rooms);
        return tag;
    }
}
