// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.SmithingRecipe;
import net.minecraft.item.crafting.SpecialRecipeSerializer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** The result is a single copy of the input, including its Forge capabilities. */
public final class SoulConduitRecipe extends SmithingRecipe {
    public static final DeferredRegister<IRecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, SoulCatcherPlus.ID);
    private static final RegistryObject<SpecialRecipeSerializer<SoulConduitRecipe>> SERIALIZER =
        SERIALIZERS.register("apply_soul_medium", () -> new SpecialRecipeSerializer<>(SoulConduitRecipe::new));

    private SoulConduitRecipe(ResourceLocation id) {
        super(id, Ingredient.EMPTY, Ingredient.of(SoulCatcherPlus.SOUL_CONDUIT.get()), ItemStack.EMPTY);
    }

    @Override public boolean matches(IInventory inventory, World world) {
        ItemStack base = inventory.getItem(0);
        return !base.isEmpty() && !SoulMedium.worksWith(base) && isAdditionIngredient(inventory.getItem(1));
    }

    @Override public ItemStack assemble(IInventory inventory) {
        ItemStack result = inventory.getItem(0).copy();
        if (result.isEmpty()) return ItemStack.EMPTY;
        result.setCount(1);
        SoulMedium.apply(result);
        return result;
    }

    @Override public boolean isSpecial() { return true; }
    @Override public IRecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
