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
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.ItemStack;

import net.minecraft.world.level.Level;

/** Inherits vanilla sword enchantment eligibility and material enchantability. */
public final class SoulScythe extends Item {
    private final ScytheTier scytheTier;
    public SoulScythe(ScytheTier tier, Item.Properties properties) {
        super(scytheProperties(tier,properties));
        this.scytheTier = tier;
    }
    private static Item.Properties scytheProperties(ScytheTier tier, Item.Properties properties) {
        properties.sword(tier.material,tier.damageModifier,tier.speedModifier);
        if (tier.material == ToolMaterial.NETHERITE) properties.fireResistant();
        if (tier == ScytheTier.SUPREME) properties.repairable(Items.BONE);
        return properties;
    }
    public int summonLimit() { return scytheTier.summonLimit; }
    @Override public boolean isFoil(ItemStack stack) { return scytheTier == ScytheTier.DEBUG || super.isFoil(stack); }
    /** Main-hand scythes take precedence; another weapon does not revoke existing summons. */
    public static SoulScythe heldBy(Player player) {
        if (player.getMainHandItem().getItem() instanceof SoulScythe scythe) return scythe;
        return player.getOffhandItem().getItem() instanceof SoulScythe scythe ? scythe : null;
    }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        return SoulMedium.interact(stack, player, target);
    }
    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.scythe_limit", SummonRules.displayLimit(summonLimit())));
    }
}
