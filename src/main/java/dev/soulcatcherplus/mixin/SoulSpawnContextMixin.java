// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.SoulSpawnContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Brackets native calls in try/finally, so an exception cannot leak a summoner into later spawns. */
@Mixin(value = ServerLevel.class)
public abstract class SoulSpawnContextMixin {
    @Group(name = "soulcatcherplus$tickSource", min = 1, max = 1)
    @Redirect(method = {"tickNonPassenger"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;tick()V"), require = 0)
    private void soulcatcherplus$tickOfficial(Entity entity) { SoulSpawnContext.tick(entity, false); }


    @Group(name = "soulcatcherplus$passengerSource", min = 1, max = 1)
    @Redirect(method = {"tickPassenger"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;rideTick()V"), require = 0)
    private void soulcatcherplus$passengerOfficial(Entity entity) { SoulSpawnContext.tick(entity, true); }

    @Group(name = "soulcatcherplus$chunkUnload", min = 1, max = 1)
    @Redirect(method = {"unload"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;onEntityRemoved(Lnet/minecraft/world/entity/Entity;)V"),
        require = 0)
    private void soulcatcherplus$unload(ServerLevel world, Entity entity) { SoulSpawnContext.unload(world, entity); }

}
