// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.entity;

import dev.soulcatcherplus.SoulData;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Keeps creative inventory overflow from deleting real loot carried by a raven. */
public final class RavenItemDelivery {
    public static java.util.UUID pickupTarget(ItemEntity item) { return item.getOwner(); }
    private static final String PROTECTED_LOOT = "scp_raven_delivered";

    private RavenItemDelivery() {}

    public static void protect(ItemEntity item) { SoulData.of(item).putBoolean(PROTECTED_LOOT, true); }
    public static boolean isProtected(ItemEntity item) { return SoulData.of(item).getBoolean(PROTECTED_LOOT); }

    public static void deliver(ItemEntity item, ServerPlayer owner) {
        protect(item);
        item.setPos(owner.getX(), owner.getY() + 0.1, owner.getZ());
        // Keep native ownership, Forge pickup hooks and survival's partial insertion.
        item.playerTouch(owner);
    }

    public static boolean guardCreativeOverflow(net.minecraft.world.entity.player.Player player, ItemEntity item) {
        return !player.level.isClientSide && player.abilities.instabuild && isProtected(item)
            && !fitsWholeStack(player.inventory, item.getItem());
    }

    private static boolean fitsWholeStack(Inventory inventory, ItemStack incoming) {
        if (incoming.isEmpty()) return true;
        // The native damaged-item branch uses only an empty main-inventory slot.
        if (incoming.isDamaged()) return inventory.getFreeSlot() >= 0;
        int remaining = incoming.getCount();
        for (ItemStack stored : inventory.items) {
            remaining -= stored.isEmpty()
                ? Math.min(incoming.getMaxStackSize(), inventory.getMaxStackSize())
                : mergeSpace(inventory, stored, incoming);
            if (remaining <= 0) return true;
        }
        // Vanilla can top up the offhand, but never chooses an empty offhand or armor slot.
        return remaining <= mergeSpace(inventory, inventory.offhand.get(0), incoming);
    }

    private static int mergeSpace(Inventory inventory, ItemStack stored, ItemStack incoming) {
        if (stored.isEmpty() || !stored.isStackable() || stored.getItem() != incoming.getItem()
                || (!ItemStack.isSame(stored, incoming) || !ItemStack.tagMatches(stored, incoming))) return 0;
        return Math.max(0, Math.min(stored.getMaxStackSize(), inventory.getMaxStackSize()) - stored.getCount());
    }
}
