// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulCatcherPlus;
import java.util.Random;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/** One scroll family with a separate, explicit soul payload for each forgotten companion. */
public final class ForgottenSoulScroll extends SoulScroll {
    public ForgottenSoulScroll() { super(() -> SoulCatcherPlus.SOUL_RAVEN.get(), Rarity.RARE); }

    public static boolean isWyrm(ItemStack stack) {
        return hasStoredSoul(stack, SoulCatcherPlus.SOUL_WYRM.getId());
    }

    @Override public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        return isWyrm(stack) ? name.copy().withStyle(ChatFormatting.GOLD) : name;
    }

    private static EntityType<?>[] souls() {
        return new EntityType<?>[] {SoulCatcherPlus.SOUL_RAVEN.get(), SoulCatcherPlus.SOUL_COURIER.get(),
            SoulCatcherPlus.SOUL_SHAMAN.get(), SoulCatcherPlus.SOUL_WYRM.get()};
    }

    public static boolean contains(String type) {
        for (EntityType<?> soul : souls()) if (net.minecraft.core.Registry.ENTITY_TYPE.getKey(soul).toString().equals(type)) return true;
        return false;
    }

    public ItemStack chestLoot(Random random, boolean overworld) {
        EntityType<?>[] available = souls();
        EntityType<?> selected = available[random.nextInt(available.length)];
        if (selected != SoulCatcherPlus.SOUL_WYRM.get()) return preset(selected);
        return overworld ? new ItemStack(SoulCatcherPlus.INACTIVE_SOUL_SCROLL.get()) : ItemStack.EMPTY;
    }

    @Override public void fillItemCategory(CreativeModeTab group, NonNullList<ItemStack> items) {
        if (!allowdedIn(group)) return;
        for (EntityType<?> soul : souls()) items.add(preset(soul));
    }
}
