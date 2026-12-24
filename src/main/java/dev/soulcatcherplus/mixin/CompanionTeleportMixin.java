// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.SoulService;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Commands and waypoint mods share the connection teleport, including relative coordinates. */
@Mixin(value = ServerGamePacketListenerImpl.class, remap = false)
public abstract class CompanionTeleportMixin {
    @Inject(method = {"teleport(DDDFFLjava/util/Set;Z)V", "m_143617_(DDDFFLjava/util/Set;Z)V"}, at = @At("HEAD"))
    private void soulcatcherplus$beforeTeleport(CallbackInfo ci) {
        var player = ((ServerGamePacketListenerImpl) (Object) this).player;
        if (player.isAddedToWorld() && !player.isChangingDimension()) SoulService.beforeTeleport(player);
    }
}
