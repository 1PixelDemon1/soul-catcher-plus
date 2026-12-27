// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.entity.SoulBoltEntity;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ClientPacketListener.class)
abstract class SoulSpawnPacketMixin {
    @Shadow private ClientLevel level;

    // 1.16.5's vanilla handler only constructs a fixed list of non-living entities.
    @Inject(method = "handleAddEntity", at = @At("TAIL"))
    private void spawnSoulEntity(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        if (packet.getType() != SoulCatcherPlus.REMNANT.get() && packet.getType() != SoulCatcherPlus.SOUL_BOLT.get()) return;
        Entity entity = packet.getType().create(level);
        if (entity == null) return;
        entity.setId(packet.getId());
        entity.setUUID(packet.getUUID());
        entity.setPacketCoordinates(packet.getX(), packet.getY(), packet.getZ());
        entity.moveTo(packet.getX(), packet.getY(), packet.getZ(), packet.getyRot() * 360f / 256, packet.getxRot() * 360f / 256);
        entity.xRotO = entity.xRot;
        entity.yRotO = entity.yRot;
        entity.setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
        if (entity instanceof SoulBoltEntity bolt) bolt.setOwner(level.getEntity(packet.getData()));
        level.putNonPlayerEntity(packet.getId(), entity);
    }
}
