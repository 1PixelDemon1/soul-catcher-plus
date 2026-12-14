// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.entity;

import dev.soulcatcherplus.api.SoulAdapter;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.ServerPlayerEntity;

public final class SoulWyrmAdapter implements SoulAdapter {
    @Override public boolean canCapture(MobEntity mob, ServerPlayerEntity player) { return false; }
    @Override public boolean usesStandardBrain(MobEntity mob) { return !mob.isVehicle(); }
}
