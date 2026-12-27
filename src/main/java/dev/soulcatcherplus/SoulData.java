// SPDX-License-Identifier: MIT
package dev.soulcatcherplus;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public interface SoulData {
    CompoundTag soulcatcherplus$data();
    boolean soulcatcherplus$loaded();
    void soulcatcherplus$markFresh();

    static CompoundTag of(Entity entity) {
        return ((SoulData) entity).soulcatcherplus$data();
    }

    static void register() {
        ServerPlayerEvents.COPY_FROM.register((previous, player, alive) -> {
            CompoundTag old = of(previous);
            if (old.contains("PlayerPersisted")) {
                of(player).put("PlayerPersisted", old.getCompoundOrEmpty("PlayerPersisted").copy());
            }
        });
    }
}
