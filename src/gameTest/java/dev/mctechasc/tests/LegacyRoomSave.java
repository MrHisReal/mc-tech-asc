package dev.mctechasc.tests;

import dev.mctechasc.RoomDirectory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** Load this computer's pre-trace save record alongside the other rooms in the test world. */
final class LegacyRoomSave {
    static void load(ServerLevel interior, ServerLevel base, BlockPos computer, BlockPos entry) {
        var storage = interior.getDataStorage();
        var registries = interior.registryAccess();
        String key = "mctechasc_rooms";
        var directory = storage.computeIfAbsent(RoomDirectory.FACTORY, key);
        var data = directory.save(new CompoundTag(), registries).copy();
        var legacy = new CompoundTag();
        legacy.putLong("entry", entry.asLong());
        data.getCompound("rooms").put(base.dimension().location() + "/" + computer.asLong(), legacy);
        storage.set(key, RoomDirectory.FACTORY.deserializer().apply(data, registries));
    }
}
