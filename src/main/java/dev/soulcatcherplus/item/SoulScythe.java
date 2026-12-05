// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.data.SummonRules;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ItemTier;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.world.World;

/** Inherits vanilla sword enchantment eligibility and material enchantability. */
public final class SoulScythe extends SwordItem {
    private final ScytheTier scytheTier;
    public SoulScythe(ScytheTier tier) {
        super(tier.material, tier.damageModifier, tier.speedModifier,
            tier.material == ItemTier.NETHERITE ? new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB).fireResistant() : new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB));
        this.scytheTier = tier;
    }
    public int summonLimit() { return scytheTier.summonLimit; }
    @Override public boolean isFoil(ItemStack stack) { return scytheTier == ScytheTier.DEBUG || super.isFoil(stack); }
    @Override public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return scytheTier == ScytheTier.SUPREME ? ingredient.getItem() == Items.BONE : super.isValidRepairItem(stack, ingredient);
    }
    /** Main-hand scythes take precedence; another weapon does not revoke existing summons. */
    public static SoulScythe heldBy(PlayerEntity player) {
        if (player.getMainHandItem().getItem() instanceof SoulScythe scythe) return scythe;
        return player.getOffhandItem().getItem() instanceof SoulScythe scythe ? scythe : null;
    }
    @Override public ActionResultType interactLivingEntity(ItemStack stack, PlayerEntity player, LivingEntity target, Hand hand) {
        return SoulMedium.interact(stack, player, target);
    }
    @Override public void appendHoverText(ItemStack stack, World level, java.util.List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new net.minecraft.util.text.TranslationTextComponent("item.soulcatcherplus.scythe_limit",
            SummonRules.displayLimit(summonLimit())));
    }
}
