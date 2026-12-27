// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** Posted before state or resource consumption. */
public abstract class SoulEvent {
    public interface Listener {
        boolean cancel(SoulEvent event);
    }

    public static final net.fabricmc.fabric.api.event.Event<Listener> BEFORE =
        net.fabricmc.fabric.api.event.EventFactory.createArrayBacked(Listener.class, listeners -> event -> {
            for (Listener listener : listeners) if (listener.cancel(event)) return true;
            return false;
        });

    public static boolean cancelled(SoulEvent event) {
        return BEFORE.invoker().cancel(event);
    }

    public final ServerPlayer player;
    public final Mob mob;
    protected SoulEvent(ServerPlayer player, Mob mob) { this.player = player; this.mob = mob; }
    public static final class Capture extends SoulEvent {
        public Capture(ServerPlayer player, Mob mob) { super(player, mob); }
    }
    public static final class Summon extends SoulEvent {
        public Summon(ServerPlayer player, Mob mob) { super(player, mob); }
    }
}
