// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.integration;

import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

/** Optional data-driven guide: no Patchouli classes are linked by the core mod. */
public final class PatchouliGuide {
    private static final Identifier BOOK_ITEM = Identifier.fromNamespaceAndPath("patchouli", "guide_book");
    private static final String BOOK_ID = SoulCatcherPlus.ID + ":soul_guide";
    private static final String RECEIVED = "scp_received_soul_guide";

    public static void login(ServerPlayer player) {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("patchouli")) return;
        CompoundTag persistent = dev.soulcatcherplus.SoulData.of(player).getCompoundOrEmpty("PlayerPersisted");
        if (persistent.getBooleanOr(RECEIVED, false)) return;
        Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(BOOK_ITEM).orElse(null);
        if (item == null || item == Items.AIR) return;
        ItemStack book = new ItemStack(item);
        dev.soulcatcherplus.data.SoulItemData.update(book, tag -> tag.putString("patchouli:book",BOOK_ID));
        // The book is unstackable; creative add() would otherwise destroy it when full.
        if (player.getInventory().getFreeSlot() >= 0) player.getInventory().add(book);
        if (!book.isEmpty()) {
            ItemEntity dropped = player.drop(book, false, net.minecraft.util.Prediction.SERVER_ONLY);
            if (dropped == null) return;
            dropped.setTarget(player.getUUID());
            dropped.setNoPickUpDelay();
        }
        persistent.putBoolean(RECEIVED, true);
        dev.soulcatcherplus.SoulData.of(player).put("PlayerPersisted", persistent);
    }

    public static boolean protectCreativeOverflow(Player player, ItemStack stack) {
        if (!player.level().isClientSide() && player.getAbilities().instabuild && player.getInventory().getFreeSlot() < 0
                && BOOK_ITEM.equals(stack.getItem().builtInRegistryHolder().key().identifier()) && !dev.soulcatcherplus.data.SoulItemData.read(stack).isEmpty()
                && BOOK_ID.equals(dev.soulcatcherplus.data.SoulItemData.read(stack).getStringOr("patchouli:book", ""))) return true;
            return false;
    }

    private PatchouliGuide() {}
}
