package dev.mctechasc;

import javax.annotation.Nullable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

final class Visits {
    static final ResourceKey<Level> INTERIOR = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(ComputerUpload.ID, "interior"));
    private static final String VISIT = "mctechasc:visit";

    @Nullable
    static CompoundTag data(ServerPlayer player) {
        CompoundTag saved = player.getPersistentData();
        return saved.contains(VISIT, CompoundTag.TAG_COMPOUND) ? saved.getCompound(VISIT) : null;
    }

    static void setData(ServerPlayer player, CompoundTag visit) {
        player.getPersistentData().put(VISIT, visit);
    }

    static void upload(ServerPlayer player, BlockPos computer) {
        ServerLevel base = player.serverLevel();
        ServerLevel interior = base.getServer().getLevel(INTERIOR);
        if (interior == null || base == interior || data(player) != null) {
            return;
        }
        BlockPos entry = prepareRoom(interior, base, computer);
        CompoundTag visit = new CompoundTag();
        visit.putString("dimension", base.dimension().location().toString());
        visit.putLong("computer", computer.asLong());
        visit.putLong("room", entry.asLong());
        visit.putLong("generation", RoomDirectory.generation(interior, base, computer));
        visit.putDouble("x", player.getX());
        visit.putDouble("y", player.getY());
        visit.putDouble("z", player.getZ());
        visit.putFloat("yaw", player.getYRot());
        visit.putFloat("pitch", player.getXRot());
        if (!BodyInventory.leaveBody(player, visit)) {
            return;
        }
        setData(player, visit);
        player.stopRiding();
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.teleportTo(interior, entry.getX() + 0.5, entry.getY(), entry.getZ() + 0.5, 180, 0);
        if (player.serverLevel() != interior) {
            BodyInventory.restore(player, base, visit);
            player.getPersistentData().remove(VISIT);
            return;
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    static void useLogout(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != INTERIOR) {
            return;
        }
        CompoundTag visit = data(player);
        if (visit == null || !event.getPos().equals(Interior.logoutButton(entry(visit)))
                || !player.level().getBlockState(event.getPos()).is(Blocks.STONE_BUTTON)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        leave(player);
    }

    static BlockPos entry(CompoundTag visit) {
        return BlockPos.of(visit.getLong("room"));
    }

    static BlockPos computer(CompoundTag visit) {
        return BlockPos.of(visit.getLong("computer"));
    }

    @Nullable
    static CompoundTag visitTo(ServerPlayer player, ServerLevel base, BlockPos pos) {
        CompoundTag visit = data(player);
        return visit != null && pos.equals(computer(visit)) && base == base(player, visit) ? visit : null;
    }

    static Vec3 origin(CompoundTag visit) {
        return new Vec3(visit.getDouble("x"), visit.getDouble("y"), visit.getDouble("z"));
    }

    @Nullable
    static ServerLevel base(ServerPlayer player, CompoundTag visit) {
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.parse(visit.getString("dimension")));
        return player.serverLevel().getServer().getLevel(dimension);
    }

    static void leave(ServerPlayer player) {
        CompoundTag visit = data(player);
        if (visit == null) {
            return;
        }
        ServerLevel base = base(player, visit);
        if (base == null) {
            return;
        }
        Vec3 origin = origin(visit);
        player.teleportTo(base, origin.x, origin.y, origin.z,
                visit.getFloat("yaw"), visit.getFloat("pitch"));
        if (player.serverLevel() != base) {
            return;
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        BodyInventory.restore(player, base, visit);
        player.getPersistentData().remove(VISIT);
    }

    static void computerRemoved(ServerLevel base, BlockPos pos) {
        ServerLevel interior = base.getServer().getLevel(INTERIOR);
        if (interior != null) {
            RoomDirectory.computerRemoved(interior, base, pos);
        }
        for (ServerPlayer player : base.getServer().getPlayerList().getPlayers()) {
            if (visitTo(player, base, pos) != null) {
                leaveBrokenComputer(player, pos);
            }
        }
    }

    static void checkReturningVisit(ServerPlayer player) {
        CompoundTag visit = data(player);
        if (visit != null && player.level().dimension() == INTERIOR) {
            ServerLevel base = base(player, visit);
            BlockPos computer = computer(visit);
            if (base == null) {
                return;
            }
            if (RoomDirectory.generation(player.serverLevel(), base, computer) != visit.getLong("generation")
                    || !base.getBlockState(computer).is(ComputerUpload.COMPUTER.get())) {
                leaveBrokenComputer(player, computer);
            } else {
                prepareRoom(player.serverLevel(), base, computer);
            }
        }
    }

    private static BlockPos prepareRoom(ServerLevel interior, ServerLevel base, BlockPos computer) {
        BlockPos entry = RoomDirectory.entry(interior, base, computer);
        BaseLamp.refreshControls(interior, entry, base, computer);
        return entry;
    }

    private static void leaveBrokenComputer(ServerPlayer player, BlockPos computer) {
        leave(player);
        if (data(player) == null) {
            player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(computer));
        }
    }
}
