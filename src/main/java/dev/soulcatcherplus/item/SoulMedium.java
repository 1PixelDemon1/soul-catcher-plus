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
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ActionResultType;

/** Soul actions shared by scythes and items upgraded at a smithing table. */
public final class SoulMedium {
    public static final int BASE_SLOTS = 1;
    private static final String TAG = "soulcatcherplus:soul_medium";

    public static boolean isApplied(ItemStack stack) {
        CompoundNBT tag = stack.getTag();
        return !stack.isEmpty() && tag != null && tag.getBoolean(TAG);
    }

    static void apply(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(TAG, true);
    }

    public static boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof SoulScythe || isApplied(stack);
    }

    public static int baseSlots(PlayerEntity player) {
        SoulScythe scythe = SoulScythe.heldBy(player);
        if (scythe != null) return scythe.summonLimit();
        return isApplied(player.getMainHandItem()) || isApplied(player.getOffhandItem()) ? BASE_SLOTS : 0;
    }

    public static ActionResultType interact(ItemStack stack, PlayerEntity player, LivingEntity target) {
        if (!(target instanceof MobEntity mob) || target instanceof SoulCourierEntity
                || target instanceof SoulWyrmEntity wyrm && wyrm.acceptsMountInteraction(player)) return ActionResultType.PASS;
        if (player instanceof ServerPlayerEntity server) {
            SoulMinions.tryInherit(mob);
            PlayerSouls collection = SoulService.data(server);
            if (CompanionBrain.isSoul(mob)) {
                if (PylonSouls.isPylon(mob)) return ActionResultType.SUCCESS;
                if (CompanionBrain.owner(mob).equals(server.getUUID())) {
                    collection.selected = mob.getPersistentData().getUUID(CompanionBrain.ENTRY);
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
                    return ActionResultType.FAIL;
                }
                if (!mark(server, mob)) return ActionResultType.FAIL;
            }
            if (stack.getItem() instanceof SoulScythe) player.getCooldowns().addCooldown(stack.getItem(), 5);
        }
        return ActionResultType.sidedSuccess(player.level.isClientSide);
    }

    /** A bolt was paid for at launch and always marks, even in command mode. */
    public static void markFromBolt(ServerPlayerEntity shooter, MobEntity mob) {
        if (!mob.isAlive() || mob instanceof SoulCourierEntity) return;
        SoulMinions.tryInherit(mob);
        if (!CompanionBrain.isSoul(mob)) mark(shooter, mob);
    }

    private static boolean mark(ServerPlayerEntity server, MobEntity mob) {
        if (!SoulProfiles.get(mob).enabled() || !SoulAdapters.get(mob).canCapture(mob, server)) {
            SoulService.message(server, "unsupported");
            return false;
        }
        CompoundNBT data = mob.getPersistentData();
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
