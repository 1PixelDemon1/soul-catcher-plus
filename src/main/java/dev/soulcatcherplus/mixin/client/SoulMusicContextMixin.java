// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import dev.soulcatcherplus.client.SoulMusic;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Associate sounds emitted by native client ticks with the entity that requested them. */
@Mixin(value = ClientLevel.class)
public abstract class SoulMusicContextMixin {
    // Optional source attribution when another mod takes over client entity ticking.
    @Redirect(method = {"tickNonPassenger"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;tick()V"), require = 0)
    private void soulcatcherplus$tickOfficial(Entity entity) { SoulMusic.tickEntity(entity, false); }


    @Redirect(method = {"tickPassenger"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;rideTick()V"), require = 0)
    private void soulcatcherplus$passengerOfficial(Entity entity) { SoulMusic.tickEntity(entity, true); }

}
