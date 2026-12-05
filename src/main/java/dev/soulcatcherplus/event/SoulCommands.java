// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.companion.SoulCages;
import dev.soulcatcherplus.item.SoulCage;
import net.minecraft.command.Commands;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Operator commands for soul energy and scroll grants. */
@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID)
public final class SoulCommands {
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soulcatcher")
            .then(SoulScrollCommand.branch())
            .then(Commands.literal("energy").requires(source -> source.hasPermission(2))
                .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1000000))
                    .executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        SoulCages.Pool pool = SoulCages.pool(player);
                        if (!pool.present()) {
                            context.getSource().sendFailure(new net.minecraft.util.text.TranslationTextComponent("message.soulcatcherplus.cage_needed"));
                            return 0;
                        }
                        int stored = SoulCages.set(player, IntegerArgumentType.getInteger(context, "amount"));
                        context.getSource().sendSuccess(new net.minecraft.util.text.TranslationTextComponent("command.soulcatcherplus.energy",
                            SoulCages.location(pool.displaySlot()), SoulCage.displayAmount(pool.unlimited() ? pool.energy() : stored),
                            SoulCage.displayAmount(pool.capacity())), false);
                        return 1;
                    }))));
    }
}
