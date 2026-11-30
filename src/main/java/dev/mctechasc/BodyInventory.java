package dev.mctechasc;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

final class BodyInventory {
    // Online visitors reattach at login. Discard leftover tickets after an unclean shutdown.
    private static final TicketController BODY_TICKETS = new TicketController(
            ResourceLocation.fromNamespaceAndPath(ComputerUpload.ID, "body"),
            (base, tickets) -> tickets.getEntityTickets().keySet().forEach(tickets::removeAllTickets));

    static void registerTickets(RegisterTicketControllersEvent event) {
        event.register(BODY_TICKETS);
    }

    static boolean leaveBody(ServerPlayer player, CompoundTag visit) {
        ServerLevel base = player.serverLevel();
        OccupantBody body = new OccupantBody(ComputerUpload.BODY.get(), base);
        body.standInFor(player);
        if (!base.addFreshEntity(body)) {
            return false;
        }
        visit.putUUID("body", body.getUUID());
        Inventory inventory = player.getInventory();
        visit.put("inventory", inventory.save(new ListTag()));
        visit.putInt("selected", inventory.selected);
        inventory.clearContent();
        inventory.setChanged();
        player.inventoryMenu.broadcastChanges();
        ticket(base, visit, true);
        return true;
    }

    static void restore(ServerPlayer player, ServerLevel base, CompoundTag visit) {
        if (!visit.hasUUID("body")) {
            return; // Visits saved before bodies were introduced retained their inventory.
        }
        if (base.getEntity(visit.getUUID("body")) instanceof OccupantBody body) {
            body.discard();
        }
        Inventory inventory = player.getInventory();
        List<ItemStack> acquiredInside = new ArrayList<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (!inventory.getItem(slot).isEmpty()) {
                acquiredInside.add(inventory.removeItemNoUpdate(slot));
            }
        }
        inventory.load(visit.getList("inventory", CompoundTag.TAG_COMPOUND));
        inventory.selected = visit.getInt("selected");
        player.connection.send(new ClientboundSetCarriedItemPacket(inventory.selected));
        for (ItemStack stack : acquiredInside) {
            inventory.placeItemBackInInventory(stack);
        }
        inventory.setChanged();
        player.inventoryMenu.broadcastChanges();
        ticket(base, visit, false);
    }

    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            updateTicket(player, true);
            Visits.checkReturningVisit(player);
        }
    }

    static void disconnect(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            updateTicket(player, false);
        }
    }

    static void clonePlayer(PlayerEvent.Clone event) {
        if (event.isWasDeath() && event.getOriginal() instanceof ServerPlayer original
                && event.getEntity() instanceof ServerPlayer respawned) {
            CompoundTag visit = Visits.data(original);
            if (visit != null) {
                Visits.setData(respawned, visit.copy());
            }
        }
    }

    static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Visits.data(player) != null
                && player.level().dimension() != Visits.INTERIOR) {
            Visits.leave(player);
        }
    }

    private static void updateTicket(ServerPlayer player, boolean add) {
        CompoundTag visit = Visits.data(player);
        if (visit != null && visit.hasUUID("body")) {
            ServerLevel base = Visits.base(player, visit);
            if (base != null) {
                ticket(base, visit, add);
            }
        }
    }

    private static void ticket(ServerLevel base, CompoundTag visit, boolean add) {
        BlockPos at = BlockPos.containing(visit.getDouble("x"), visit.getDouble("y"), visit.getDouble("z"));
        ChunkPos chunk = new ChunkPos(at);
        BODY_TICKETS.forceChunk(base, visit.getUUID("body"), chunk.x, chunk.z, add, true);
    }
}
