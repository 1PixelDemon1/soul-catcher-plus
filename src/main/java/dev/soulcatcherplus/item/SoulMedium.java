// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.api.SoulAdapters;
import dev.soulcatcherplus.companion.CompanionBrain;
import dev.soulcatcherplus.companion.SoulCages;
import dev.soulcatcherplus.companion.SoulMinions;
import dev.soulcatcherplus.companion.SoulService;
import dev.soulcatcherplus.data.PlayerSouls;
import dev.soulcatcherplus.data.SoulProfiles;
import dev.soulcatcherplus.entity.SoulCourierEntity;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import dev.soulcatcherplus.pylon.PylonSouls;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;

/** Soul actions shared by scythes and items upgraded at a smithing table. */
public final class SoulMedium {
    public static final int BASE_SLOTS = 1;
    private static final String TAG = "soulcatcherplus:soul_medium";

    public static boolean isApplied(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return !stack.isEmpty() && tag != null && tag.getBoolean(TAG);
    }

    static void apply(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(TAG, true);
    }

    public static boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof SoulScythe || isApplied(stack);
    }

    public static int baseSlots(Player player) {
        SoulScythe scythe = SoulScythe.heldBy(player);
        if (scythe != null) return scythe.summonLimit();
        return isApplied(player.getMainHandItem()) || isApplied(player.getOffhandItem()) ? BASE_SLOTS : 0;
    }

    public static InteractionResult interact(ItemStack stack, Player player, LivingEntity target) {
        if (!(target instanceof Mob mob) || target instanceof SoulCourierEntity
                || target instanceof SoulWyrmEntity wyrm && wyrm.acceptsMountInteraction(player)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            SoulMinions.tryInherit(mob);
            PlayerSouls collection = SoulService.data(server);
            if (CompanionBrain.isSoul(mob)) {
                if (PylonSouls.isPylon(mob)) return InteractionResult.SUCCESS;
                if (CompanionBrain.owner(mob).equals(server.getUUID())) {
                    collection.selected = dev.soulcatcherplus.SoulData.of(mob).getUUID(CompanionBrain.ENTRY);
                    collection.commandGroup = false;
                    SoulService.changed(server);
                    SoulService.message(server, "selected", mob.getName());
                }
            } else if (collection.commandMode) {
                SoulService.attack(server, mob);
                SoulService.message(server, "attack", mob.getName());
            } else {
                if (!SoulCages.hasCage(server)) {
                    SoulService.message(server, "cage_needed");
                    return InteractionResult.FAIL;
                }
                if (!mark(server, mob)) return InteractionResult.FAIL;
            }
            if (stack.getItem() instanceof SoulScythe) player.getCooldowns().addCooldown(stack.getItem(), 5);
        }
        return InteractionResult.sidedSuccess(player.level.isClientSide);
    }

    /** A bolt was paid for at launch and always marks, even in command mode. */
    public static void markFromBolt(ServerPlayer shooter, Mob mob) {
        if (!mob.isAlive() || mob instanceof SoulCourierEntity) return;
        SoulMinions.tryInherit(mob);
        if (!CompanionBrain.isSoul(mob)) mark(shooter, mob);
    }

    private static boolean mark(ServerPlayer server, Mob mob) {
        if (!SoulProfiles.get(mob).enabled() || !SoulAdapters.get(mob).canCapture(mob, server)) {
            SoulService.message(server, "unsupported");
            return false;
        }
        CompoundTag data = dev.soulcatcherplus.SoulData.of(mob);
        long now = server.server.overworld().getGameTime();
        if (data.hasUUID("scp_mark_owner") && data.getLong("scp_mark_until") >= now
                && !data.getUUID("scp_mark_owner").equals(server.getUUID())) {
            SoulService.message(server, "marked_other");
            return false;
        }
        data.putUUID("scp_mark_owner", server.getUUID());
        data.putLong("scp_mark_until", now + 20 * 180);
        SoulService.message(server, "marked", mob.getName());
        return true;
    }

    private SoulMedium() {}
}
