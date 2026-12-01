package dev.mctechasc;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Each dimension remembers open passages. Only loaded Cores reserve stone. */
public final class AetherCoreRoutes extends SavedData {
    private static final String NAME = "mctechasc_aether_footprints";
    private static final Factory<AetherCoreRoutes> FACTORY = new Factory<>(AetherCoreRoutes::new, AetherCoreRoutes::load);
    private final Map<BlockPos, BlockPos> owners = new HashMap<>();
    private final Map<BlockPos, AetherCoreEntity> marks = new HashMap<>();

    static AetherCoreRoutes get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    boolean available(BlockPos stone, AetherCoreEntity core) {
        var owner = marks.get(stone);
        if (owner == null || owner == core) return true;
        // A chunk can lose its ticket before its block entities receive setRemoved().
        if (core.getLevel().isLoaded(owner.getBlockPos()) && !owner.isRemoved()) return false;
        marks.remove(stone);
        return true;
    }

    boolean reserve(BlockPos stone, AetherCoreEntity core) {
        if (!available(stone, core)) return false;
        marks.put(stone, core);
        return true;
    }

    void release(BlockPos stone, AetherCoreEntity core) {
        marks.remove(stone, core);
    }

    public static void blockChanged(ServerLevel level, BlockPos pos, boolean stoneRemoved) {
        var routes = level.getDataStorage().get(FACTORY, NAME);
        if (routes == null) return;
        if (routes.owners.remove(pos) != null) routes.setDirty();
        if (stoneRemoved) {
            var core = routes.marks.remove(pos);
            if (core != null) core.invalidateMark(level);
        }
    }

    boolean belongsTo(BlockPos pos, BlockPos core) {
        return core.equals(owners.get(pos));
    }

    void record(BlockPos pos, BlockPos core) {
        if (owners.putIfAbsent(pos, core) == null) setDirty();
    }

    void removeCore(BlockPos core) {
        if (owners.values().removeIf(core::equals)) setDirty();
    }

    private static AetherCoreRoutes load(CompoundTag tag, HolderLookup.Provider registries) {
        var result = new AetherCoreRoutes();
        var pairs = tag.getLongArray("owners");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            result.owners.put(BlockPos.of(pairs[i]), BlockPos.of(pairs[i + 1]));
        }
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var pairs = new long[owners.size() * 2];
        int i = 0;
        for (var entry : owners.entrySet()) {
            pairs[i++] = entry.getKey().asLong();
            pairs[i++] = entry.getValue().asLong();
        }
        tag.putLongArray("owners", pairs);
        return tag;
    }
}
