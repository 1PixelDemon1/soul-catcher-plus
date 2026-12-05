// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.api.SoulAdapters;
import dev.soulcatcherplus.companion.*;
import dev.soulcatcherplus.data.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;

/** Inherits vanilla sword enchantment eligibility and material enchantability. */
public final class SoulScythe extends SwordItem {
    private final ScytheTier scytheTier;
    public SoulScythe(ScytheTier tier) {
        super(tier.material, tier.damageModifier, tier.speedModifier,
            tier.material == Tiers.NETHERITE ? new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB).tab(SoulCatcherPlus.SOUL_TAB).fireResistant() : new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB).tab(SoulCatcherPlus.SOUL_TAB));
        this.scytheTier = tier;
    }
    public int summonLimit() { return scytheTier.summonLimit; }
    @Override public boolean isFoil(ItemStack stack) { return scytheTier == ScytheTier.DEBUG || super.isFoil(stack); }
    @Override public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return scytheTier == ScytheTier.SUPREME ? ingredient.getItem() == Items.BONE : super.isValidRepairItem(stack, ingredient);
    }
    /** Main-hand scythes take precedence; another weapon does not revoke existing summons. */
    public static SoulScythe heldBy(Player player) {
        if (player.getMainHandItem().getItem() instanceof SoulScythe scythe) return scythe;
        return player.getOffhandItem().getItem() instanceof SoulScythe scythe ? scythe : null;
    }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        return SoulMedium.interact(stack, player, target);
    }
    @Override public void appendHoverText(ItemStack stack, Level level, java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.scythe_limit", SummonRules.displayLimit(summonLimit())));
    }
}
