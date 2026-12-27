// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.loot;

import dev.soulcatcherplus.SoulCatcherPlus;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

public final class ForgottenSoulLoot {
    private ForgottenSoulLoot() {}

    public static void register() {
        LootTableEvents.MODIFY.register((id, builder, source, registries) -> {
            if (!id.identifier().getPath().startsWith("chests/")) return;
            builder.withPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(.02f))
                .add(LootItem.lootTableItem(SoulCatcherPlus.FORGOTTEN_SOUL_SCROLL.get())
                    .apply(() -> new ForgottenScrollFunction())));
        });
    }

    private static final class ForgottenScrollFunction implements net.minecraft.world.level.storage.loot.functions.LootItemFunction {
        @Override public net.minecraft.world.item.ItemStack apply(net.minecraft.world.item.ItemStack stack,
                net.minecraft.world.level.storage.loot.LootContext context) {
            return SoulCatcherPlus.FORGOTTEN_SOUL_SCROLL.get().chestLoot(context.getRandom(),
                context.getLevel().dimension().equals(Level.OVERWORLD));
        }

        @Override public com.mojang.serialization.MapCodec<ForgottenScrollFunction> codec() {
            return TYPE;
        }
    }

    private static final com.mojang.serialization.MapCodec<ForgottenScrollFunction> TYPE =
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.LOOT_FUNCTION_TYPE,
            net.minecraft.resources.Identifier.fromNamespaceAndPath(SoulCatcherPlus.ID, "forgotten_scroll"),
            com.mojang.serialization.MapCodec.unit(new ForgottenScrollFunction()));
}
