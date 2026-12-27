// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.UpgradeRecipe;
import net.minecraft.world.item.crafting.SimpleRecipeSerializer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** The result is a single copy of the input, including its Forge capabilities. */
public final class SoulConduitRecipe extends UpgradeRecipe {
    private static final SoulRegistry.Entry<SimpleRecipeSerializer<SoulConduitRecipe>> SERIALIZER =
        SoulRegistry.register(net.minecraft.core.Registry.RECIPE_SERIALIZER, "apply_soul_medium", () -> new SimpleRecipeSerializer<>(SoulConduitRecipe::new));

    private SoulConduitRecipe(ResourceLocation id) {
        super(id, Ingredient.EMPTY, Ingredient.of(SoulCatcherPlus.SOUL_CONDUIT.get()), ItemStack.EMPTY);
    }

    @Override public boolean matches(Container inventory, Level world) {
        ItemStack base = inventory.getItem(0);
        return !base.isEmpty() && !SoulMedium.worksWith(base) && isAdditionIngredient(inventory.getItem(1));
    }

    @Override public ItemStack assemble(Container inventory) {
        ItemStack result = inventory.getItem(0).copy();
        if (result.isEmpty()) return ItemStack.EMPTY;
        result.setCount(1);
        SoulMedium.apply(result);
        return result;
    }

    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
