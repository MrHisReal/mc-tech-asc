package dev.mctechasc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Assigns a separate interior to each computer address, including across base dimensions. */
public final class RoomDirectory extends SavedData {
    public static final Factory<RoomDirectory> FACTORY = new Factory<>(RoomDirectory::new,
            (tag, registries) -> new RoomDirectory(tag.getCompound("rooms")));
    private final CompoundTag rooms;

    private RoomDirectory() {
        this(new CompoundTag());
    }

    private RoomDirectory(CompoundTag rooms) {
        this.rooms = rooms;
    }

    private static RoomDirectory get(ServerLevel interior) {
        return interior.getDataStorage().computeIfAbsent(FACTORY, "mctechasc_rooms");
    }

    private static String address(ServerLevel base, BlockPos computer) {
        return base.dimension().location() + "/" + computer.asLong();
    }

    static boolean isControlAt(ServerLevel interior, BlockPos pos) {
        CompoundTag rooms = get(interior).rooms;
        for (String address : rooms.getAllKeys()) {
            long entry = rooms.contains(address, Tag.TAG_LONG)
                    ? rooms.getLong(address) : rooms.getCompound(address).getLong("entry");
            if (Interior.isControlAt(BlockPos.of(entry), pos)) {
                return true;
            }
        }
        return false;
    }

    static long generation(ServerLevel interior, ServerLevel base, BlockPos computer) {
        return get(interior).rooms.getCompound(address(base, computer)).getLong("generation");
    }

    static void computerRemoved(ServerLevel interior, ServerLevel base, BlockPos computer) {
        RoomDirectory directory = get(interior);
        String address = address(base, computer);
        if (!directory.rooms.contains(address)) {
            return;
        }
        CompoundTag room = directory.rooms.getCompound(address);
        if (directory.rooms.contains(address, Tag.TAG_LONG)) {
            room.putLong("entry", directory.rooms.getLong(address));
        }
        room.putLong("generation", room.getLong("generation") + 1);
        room.putBoolean("rebuild", true);
        directory.rooms.put(address, room);
        directory.setDirty();
    }

    static BlockPos entry(ServerLevel interior, ServerLevel base, BlockPos computer) {
        RoomDirectory directory = get(interior);
        String address = address(base, computer);
        CompoundTag room = directory.rooms.getCompound(address);
        BlockPos entry;
        if (room.contains("entry")) {
            entry = BlockPos.of(room.getLong("entry"));
            if (!room.getBoolean("rebuild")) {
                if (!room.getBoolean("traceInstalled")) {
                    Interior.upgradeRoomSurfaces(interior, entry);
                    room.putBoolean("traceInstalled", true);
                    directory.setDirty();
                }
                return entry;
            }
        } else if (directory.rooms.contains(address, Tag.TAG_LONG)) {
            // Early scaffold rooms stored only a position. Rebuild them in place.
            entry = BlockPos.of(directory.rooms.getLong(address));
        } else {
            int index = directory.rooms.size();
            entry = new BlockPos(4 + (index % 4096) * 64, 64, 12 + (index / 4096) * 64);
        }
        Interior.build(interior, entry);
        room.putBoolean("traceInstalled", true);
        room.putLong("entry", entry.asLong());
        room.remove("rebuild");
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
