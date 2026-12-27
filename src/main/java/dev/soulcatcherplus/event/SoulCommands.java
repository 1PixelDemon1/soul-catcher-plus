// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.companion.SoulCages;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** Development/admin resource grant; ordinary gameplay earns energy from victories. */
public final class SoulCommands {
    public static void register(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("soulcatcher").then(SoulScrollCommand.branch())
            .then(Commands.literal("energy").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1000000))
                    .executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        SoulCages.Pool pool = SoulCages.pool(player);
                        if (!pool.present()) {
                            context.getSource().sendFailure(Component.translatable("message.soulcatcherplus.cage_needed"));
                            return 0;
                        }
                        int stored = SoulCages.set(player, IntegerArgumentType.getInteger(context, "amount"));
                        context.getSource().sendSuccess(() -> Component.translatable("command.soulcatcherplus.energy",
                            SoulCages.location(pool.displaySlot()), dev.soulcatcherplus.item.SoulCage.displayAmount(pool.unlimited() ? pool.energy() : stored), dev.soulcatcherplus.item.SoulCage.displayAmount(pool.capacity())), false);
                        return 1;
                    }))));
    }
}
