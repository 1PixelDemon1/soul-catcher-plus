// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.DebugSoulCollection;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;

public final class DebugSoulScroll extends Item {
    public DebugSoulScroll(Properties properties) { super(properties.stacksTo(1)); }

    @Override public boolean isFoil(ItemStack stack) { return true; }

    @Override public InteractionResultHolder<ItemStack> use(Level world, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide) return InteractionResultHolder.success(stack);
        if (!(user instanceof ServerPlayer player) || !DebugSoulCollection.start(player)) return InteractionResultHolder.fail(stack);
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}
