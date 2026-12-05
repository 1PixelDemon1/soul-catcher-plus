// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import com.mojang.serialization.MapCodec;
import dev.soulcatcherplus.SoulCatcherPlus;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SoulConduitRecipe implements SmithingRecipe {
    private static final SoulConduitRecipe INSTANCE = new SoulConduitRecipe();
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, SoulCatcherPlus.ID);
    private static final RegistryObject<RecipeSerializer<SoulConduitRecipe>> SERIALIZER =
        SERIALIZERS.register("apply_soul_medium", () ->
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE)));

    private Ingredient base;

    @Override public Ingredient baseIngredient() {
        if (base == null) base = Ingredient.of(BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR));
        return base;
    }

    @Override public Optional<Ingredient> templateIngredient() { return Optional.empty(); }

    @Override public Optional<Ingredient> additionIngredient() {
        return Optional.of(Ingredient.of(SoulCatcherPlus.SOUL_CONDUIT.get()));
    }

    @Override public boolean matches(SmithingRecipeInput input, Level level) {
        return input.template().isEmpty() && !input.base().isEmpty() && !SoulMedium.worksWith(input.base())
            && input.addition().is(SoulCatcherPlus.SOUL_CONDUIT.get());
    }

    @Override public ItemStack assemble(SmithingRecipeInput input) {
        ItemStack result = input.base().copyWithCount(1);
        SoulMedium.apply(result);
        return result;
    }

    @Override public RecipeSerializer<SoulConduitRecipe> getSerializer() { return SERIALIZER.get(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
}
