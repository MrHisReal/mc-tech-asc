package dev.mctechasc;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Temporarily equips the owner for vanilla damage resolution. Only a damaging hit ends the visit. */
record BodyHit(OccupantBody body, ServerPlayer owner, CompoundTag visit, DamageSource source, Inventory inside) {
    private static final Map<ServerPlayer, BodyHit> IN_PROGRESS = new HashMap<>();

    static boolean apply(OccupantBody body, ServerPlayer player, DamageSource source, float amount) {
        CompoundTag visit = Visits.data(player);
        if (visit == null || IN_PROGRESS.containsKey(player)) {
            return false;
        }
        Inventory inventory = player.getInventory();
        Inventory inside = new Inventory(player);
        inside.replaceWith(inventory);
        BodyHit hit = new BodyHit(body, player, visit, source, inside);
        IN_PROGRESS.put(player, hit);
        try {
            inventory.load(visit.getList("inventory", CompoundTag.TAG_COMPOUND));
            inventory.selected = visit.getInt("selected");
            player.detectEquipmentUpdates();
            return player.hurt(source, amount);
        } finally {
            if (IN_PROGRESS.remove(player, hit)) {
                hit.putGearBack();
                player.detectEquipmentUpdates();
            }
        }
    }

    static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BodyHit hit = IN_PROGRESS.get(player);
        if (hit == null || hit.source != event.getSource() || (event.getNewDamage() <= 0
                && event.getReduction(DamageContainer.Reduction.ABSORPTION) <= 0)) {
            return;
        }
        // Damage has been resolved. Return before vanilla processes knockback, totems and death.
        IN_PROGRESS.remove(player);
        hit.putGearBack();
        Visits.leave(player);
    }

    private void putGearBack() {
        Inventory inventory = owner.getInventory();
        visit.put("inventory", inventory.save(new ListTag()));
        body.showEquipment(owner);
        inventory.replaceWith(inside);
    }
}
