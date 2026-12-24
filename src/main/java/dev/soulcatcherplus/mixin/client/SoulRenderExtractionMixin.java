// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;
import dev.soulcatcherplus.client.SoulRenderState;
import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(EntityRenderer.class)
public abstract class SoulRenderExtractionMixin {
    @Inject(method="createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",at=@At("RETURN"))
    private void soulcatcherplus$capture(Entity entity,float partial,CallbackInfoReturnable<EntityRenderState> callback) {
        var state=callback.getReturnValue();
        boolean soul=CompanionBrain.isSoul(entity);
        ((SoulRenderState)state).soulcatcherplus$capture(entity.getUUID(), soul, dev.soulcatcherplus.client.SoulAppearances.of(entity));
        SoulRenderState.Saddle saddle = null;
        var player = entity instanceof net.minecraft.world.entity.player.Player rider ? rider
            : entity instanceof dev.soulcatcherplus.entity.SoulRavenEntity raven && raven.isPerched()
                ? raven.perchOwner() : null;
        if (player != null
                && player.getVehicle() instanceof dev.soulcatcherplus.entity.SoulWyrmEntity wyrm) {
            var seat = wyrm.riderPose(player, partial);
            var heading = seat.heading();
            var rotation = new org.joml.Quaternionf().rotationAxis((float)Math.toRadians(seat.pitch()),
                (float)heading.z, 0, (float)-heading.x);
            saddle = new SoulRenderState.Saddle(seat.hips().subtract(player.getPosition(partial)), rotation);
            if (state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState living) {
                double yaw = Math.toRadians(player.getViewYRot(partial));
                float tilt = seat.pitch() * (float)(heading.z * Math.cos(yaw) - heading.x * Math.sin(yaw));
                living.xRot = Math.clamp(living.xRot - tilt, -90f, 90f);
            }
        }
        ((SoulRenderState)state).soulcatcherplus$setSaddle(saddle);
        if(soul) state.nameTag=null;
    }
}
