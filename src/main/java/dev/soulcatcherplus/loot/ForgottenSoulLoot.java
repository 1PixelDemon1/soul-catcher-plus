// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.loot;

import dev.soulcatcherplus.SoulCatcherPlus;
import net.fabricmc.fabric.api.loot.v1.event.LootTableLoadingCallback;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

public final class ForgottenSoulLoot {
    private ForgottenSoulLoot() {}

    public static void register() {
        LootTableLoadingCallback.EVENT.register((resources, tables, id, builder, setter) -> {
            if (!id.getPath().startsWith("chests/")) return;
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

        @Override public net.minecraft.world.level.storage.loot.functions.LootItemFunctionType getType() {
            return TYPE;
        }
    }

    private static final net.minecraft.world.level.storage.loot.functions.LootItemFunctionType TYPE =
        net.minecraft.core.Registry.register(net.minecraft.core.Registry.LOOT_FUNCTION_TYPE,
            new net.minecraft.resources.ResourceLocation(SoulCatcherPlus.ID, "forgotten_scroll"),
            new net.minecraft.world.level.storage.loot.functions.LootItemFunctionType(
                new net.minecraft.world.level.storage.loot.Serializer<ForgottenScrollFunction>() {
                    public void serialize(com.google.gson.JsonObject json, ForgottenScrollFunction function, com.google.gson.JsonSerializationContext context) {}
                    public ForgottenScrollFunction deserialize(com.google.gson.JsonObject json, com.google.gson.JsonDeserializationContext context) {
                        return new ForgottenScrollFunction();
                    }
                }));
}
