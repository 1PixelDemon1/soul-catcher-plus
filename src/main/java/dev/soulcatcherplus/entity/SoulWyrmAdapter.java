// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.entity;

import dev.soulcatcherplus.api.SoulAdapter;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;

public final class SoulWyrmAdapter implements SoulAdapter {
    @Override public boolean canCapture(Mob mob, ServerPlayer player) { return false; }
    @Override public boolean usesStandardBrain(Mob mob) { return !mob.isVehicle(); }
}
