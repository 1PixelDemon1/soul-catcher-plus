// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.DebugSoulCollection;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public final class DebugSoulScroll extends Item {
    public DebugSoulScroll(Properties properties) { super(properties.stacksTo(1)); }

    @Override public boolean isFoil(ItemStack stack) { return true; }

    @Override public ActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (world.isClientSide) return ActionResult.success(stack);
        if (!(user instanceof ServerPlayerEntity player) || !DebugSoulCollection.start(player)) return ActionResult.fail(stack);
        if (!player.isCreative()) stack.shrink(1);
        return ActionResult.consume(stack);
    }
}
