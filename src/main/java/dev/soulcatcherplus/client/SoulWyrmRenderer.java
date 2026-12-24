// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.client.model.SoulShamanModel.Material;
import dev.soulcatcherplus.client.model.SoulWyrmModel;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID, value = Dist.CLIENT)
public final class SoulWyrmRenderer extends MobRenderer<SoulWyrmEntity, SoulWyrmModel> {
    private static final Material[] MATERIALS = Material.values();
    // PlayerRenderer scales by 15/16; the seated biped's hips are twelve model units above its origin.
    private static final double RIDER_HIP_HEIGHT = (1.501 - 12.0 / 16) * 15.0 / 16;

    public SoulWyrmRenderer(EntityRendererManager manager) {
        super(manager, new SoulWyrmModel(), .48f);
        addLayer(new LayerRenderer<SoulWyrmEntity, SoulWyrmModel>(this) {
            @Override public void render(MatrixStack pose, IRenderTypeBuffer buffers, int light,
                    SoulWyrmEntity wyrm, float swing, float amount, float partialTick, float age, float yaw, float pitch) {
                if (wyrm.isInvisible()) return;
                int overlay = getOverlayCoords(wyrm, 0);
                for (Material material : MATERIALS) {
                    if (material == Material.CLOTH) continue;
                    getParentModel().render(material, pose, buffers.getBuffer(RenderType.entityTranslucentCull(material.texture)),
                        material.emissive ? LightTexture.pack(15, 15) : light, overlay, 1, 1, 1, 1);
                }
            }
        });
    }

    @com.github.bsideup.jabel.Desugar
    private record RiderState(PlayerEntity player, MatrixStack pose, float pitch, float oldPitch) {}
    private static final Deque<RiderState> RIDERS = new ArrayDeque<>();

    // Enter inside PlayerRenderer's super.render, after the cancellable player pre-event.
    // Even if a listener cancels living rendering, PlayerRenderer still fires its outer Post.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placeRider(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof PlayerEntity player)
                || !(player.getVehicle() instanceof SoulWyrmEntity wyrm)
                || !(event.getRenderer() instanceof PlayerRenderer)) return;
        float partialTick = event.getPartialRenderTick();
        var seat = wyrm.riderPose(player, partialTick);
        var heading = seat.heading();
        MatrixStack pose = event.getMatrixStack();
        RIDERS.push(new RiderState(player, pose, player.xRot, player.xRotO));
        pose.pushPose();
        applyRiderPose(pose, seat, player.getPosition(partialTick));

        // Vanilla applies the look pitch again at the neck. Keep only the angle relative to the saddle.
        float yaw = MathHelper.rotLerp(partialTick, player.yRotO, player.yRot) * ((float)Math.PI / 180);
        float tilt = seat.pitch() * (float)(heading.z * MathHelper.cos(yaw) - heading.x * MathHelper.sin(yaw));
        player.xRot = MathHelper.clamp(player.xRot - tilt, -90, 90);
        player.xRotO = MathHelper.clamp(player.xRotO - tilt, -90, 90);
    }

    static void applyRiderPose(MatrixStack pose, SoulWyrmEntity.RiderPose seat, Vector3d origin) {
        var offset = seat.hips().subtract(origin);
        var heading = seat.heading();
        pose.translate(offset.x, offset.y, offset.z);
        pose.mulPose(new Vector3f((float)heading.z, 0, (float)-heading.x).rotationDegrees(seat.pitch()));
        pose.translate(0, -RIDER_HIP_HEIGHT, 0);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void restoreRiderTransform(RenderPlayerEvent.Post event) {
        RiderState state = RIDERS.peek();
        if (state == null || state.player() != event.getPlayer() || state.pose() != event.getMatrixStack()) return;
        RIDERS.pop();
        state.player().xRot = state.pitch();
        state.player().xRotO = state.oldPitch();
        state.pose().popPose();
    }

    @Override public ResourceLocation getTextureLocation(SoulWyrmEntity wyrm) { return Material.CLOTH.texture; }
}
