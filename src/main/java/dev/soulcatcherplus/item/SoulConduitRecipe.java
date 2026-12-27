// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulRegistry;
import com.mojang.serialization.MapCodec;
import dev.soulcatcherplus.SoulCatcherPlus;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

public final class SoulConduitRecipe implements SmithingRecipe {
    private static final SoulConduitRecipe INSTANCE = new SoulConduitRecipe();
    private static final SoulRegistry.Entry<RecipeSerializer<SoulConduitRecipe>> SERIALIZER =
        SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.RECIPE_SERIALIZER, "apply_soul_medium", () ->
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE)));

    private Ingredient base;

    @Override public Ingredient baseIngredient() {
        if (base == null) {
            // RecipeManager drops the entire slot ingredient if it contains a disabled item.
            base = Ingredient.of(BuiltInRegistries.ITEM.stream()
                .filter(item -> item != Items.AIR && item != SoulCatcherPlus.SOUL_CONDUIT.get())
                .filter(item -> item.isEnabled(FeatureFlags.DEFAULT_FLAGS)));
        }
        return base;
    }

    @Override public Optional<Ingredient> templateIngredient() { return Optional.empty(); }

    @Override public Optional<Ingredient> additionIngredient() {
        return Optional.of(Ingredient.of(SoulCatcherPlus.SOUL_CONDUIT.get()));
    }

    @Override public boolean matches(SmithingRecipeInput input, Level level) {
        return input.template().isEmpty() && baseIngredient().test(input.base()) && !SoulMedium.worksWith(input.base())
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

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
