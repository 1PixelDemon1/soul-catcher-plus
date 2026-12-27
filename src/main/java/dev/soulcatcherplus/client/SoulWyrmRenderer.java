// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.client.model.SoulShamanModel.Material;
import dev.soulcatcherplus.client.model.SoulWyrmModel;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraft.world.entity.player.Player;

public final class SoulWyrmRenderer extends MobRenderer<SoulWyrmEntity, SoulWyrmModel> {
    private static final Material[] MATERIALS = Material.values();
    // PlayerRenderer scales by 15/16; the seated biped's hips are twelve model units above its origin.
    private static final double RIDER_HIP_HEIGHT = (1.501 - 12.0 / 16) * 15.0 / 16;

    public SoulWyrmRenderer(EntityRendererProvider.Context manager) {
        super(manager, new SoulWyrmModel(), .48f);
        addLayer(new RenderLayer<SoulWyrmEntity, SoulWyrmModel>(this) {
            @Override public void render(PoseStack pose, MultiBufferSource buffers, int light,
                    SoulWyrmEntity wyrm, float swing, float amount, float partialTick, float age, float yaw, float pitch) {
                if (wyrm.isInvisible()) return;
                int overlay = getOverlayCoords(wyrm, 0);
                for (Material material : MATERIALS) {
                    if (material == Material.CLOTH) continue;
                    getParentModel().render(material, pose, buffers.getBuffer(RenderType.entityTranslucentCull(material.texture)),
                        material.emissive ? LightTexture.FULL_BRIGHT : light, overlay, 1, 1, 1, 1);
                }
            }
        });
    }

    private record RiderState(Player player, PoseStack pose, float pitch, float oldPitch) {}
    private static final Deque<RiderState> RIDERS = new ArrayDeque<>();

    public static void placeRider(Player player, float partialTick, PoseStack pose) {
        if (!(player.getVehicle() instanceof SoulWyrmEntity wyrm)) return;
        var seat = wyrm.riderPose(player, partialTick);
        var heading = seat.heading();
        RIDERS.push(new RiderState(player, pose, player.getXRot(), player.xRotO));
        pose.pushPose();
        applyRiderPose(pose, seat, player.getPosition(partialTick));

        // Vanilla applies the look pitch again at the neck. Keep only the angle relative to the saddle.
        float yaw = Mth.rotLerp(partialTick, player.yRotO, player.getYRot()) * ((float)Math.PI / 180);
        float tilt = seat.pitch() * (float)(heading.z * Mth.cos(yaw) - heading.x * Mth.sin(yaw));
        player.setXRot(Mth.clamp(player.getXRot() - tilt, -90, 90));
        player.xRotO = Mth.clamp(player.xRotO - tilt, -90, 90);
    }

    static void applyRiderPose(PoseStack pose, SoulWyrmEntity.RiderPose seat, Vec3 origin) {
        var offset = seat.hips().subtract(origin);
        var heading = seat.heading();
        pose.translate(offset.x, offset.y, offset.z);
        pose.mulPose(new org.joml.Quaternionf().rotationAxis((float)Math.toRadians(seat.pitch()), (float)heading.z, 0, (float)-heading.x));
        pose.translate(0, -RIDER_HIP_HEIGHT, 0);
    }

    public static void restoreRiderTransform(Player player, PoseStack pose) {
        RiderState state = RIDERS.peek();
        if (state == null || state.player() != player || state.pose() != pose) return;
        RIDERS.pop();
        state.player().setXRot(state.pitch());
        state.player().xRotO = state.oldPitch();
        state.pose().popPose();
    }

    @Override public ResourceLocation getTextureLocation(SoulWyrmEntity wyrm) { return Material.CLOTH.texture; }
}
