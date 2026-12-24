// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.client.model.SoulRavenModel;
import dev.soulcatcherplus.entity.SoulRavenEntity;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;

public final class SoulRavenRenderer extends MobRenderer<SoulRavenEntity, SoulRavenModel> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(SoulCatcherPlus.ID, "textures/entity/soul_raven.png");
    private static final ResourceLocation TIT_TEXTURE = new ResourceLocation(SoulCatcherPlus.ID, "textures/entity/soul_long_tailed_tit.png");
    private final SoulRavenModel tit = new SoulRavenModel(true);

    public SoulRavenRenderer(EntityRendererProvider.Context manager) {
        super(manager, new SoulRavenModel(false), 0.2f);
        addLayer(new RenderLayer<SoulRavenEntity, SoulRavenModel>(this) {
            @Override public void render(PoseStack pose, MultiBufferSource buffers, int light,
                    SoulRavenEntity raven, float swing, float amount, float partialTick,
                    float age, float yaw, float pitch) {
                if (raven.isInvisible()) return;
                getParentModel().render(SoulRavenModel.Material.EMISSIVE, pose,
                    buffers.getBuffer(RenderType.entityTranslucentCull(getTextureLocation(raven))), LightTexture.FULL_BRIGHT,
                    getOverlayCoords(raven,0), 1,1,1,1);
            }
        });
    }

    @Override public ResourceLocation getTextureLocation(SoulRavenEntity raven) {
        return raven.isLongTailedTit() ? TIT_TEXTURE : TEXTURE;
    }

    @Override public void render(SoulRavenEntity raven, float yaw, float partialTick,
            PoseStack pose, MultiBufferSource buffers, int light) {
        SoulRavenModel original = model;
        if (raven.isLongTailedTit()) model = tit;
        Player owner = raven.isPerched() && !SoulDissolves.renderingEcho() ? raven.perchOwner() : null;
        pose.pushPose();
        try {
            if (owner != null && owner.getVehicle() instanceof SoulWyrmEntity wyrm) {
                SoulWyrmRenderer.applyRiderPose(pose, wyrm.riderPose(owner, partialTick), owner.getPosition(partialTick));
                float bodyYaw = mountedBodyYaw(owner, wyrm, partialTick);
                Vec3 shoulder = SoulRavenEntity.shoulderOffset(owner, bodyYaw);
                pose.translate(shoulder.x, shoulder.y, shoulder.z);
                float ravenYaw = Mth.rotLerp(partialTick, raven.yBodyRotO, raven.yBodyRot);
                pose.mulPose(Vector3f.YP.rotationDegrees(ravenYaw - bodyYaw));
            }
            super.render(raven, yaw, partialTick, pose, buffers, light);
        } finally {
            pose.popPose();
            model = original;
        }
    }

    // LivingEntityRenderer bases seated body yaw on the mount and limits the head turn.
    private static float mountedBodyYaw(Player owner, SoulWyrmEntity wyrm, float partialTick) {
        float head = Mth.rotLerp(partialTick, owner.yHeadRotO, owner.yHeadRot);
        float mount = Mth.rotLerp(partialTick, wyrm.yBodyRotO, wyrm.yBodyRot);
        float turn = Mth.clamp(Mth.wrapDegrees(head - mount), -85f, 85f);
        return head - turn + (Math.abs(turn) > 50f ? turn * .2f : 0);
    }

    @Override public Vec3 getRenderOffset(SoulRavenEntity raven, float partialTick) {
        if (SoulDissolves.renderingEcho()) return super.getRenderOffset(raven, partialTick);
        Player owner = raven.perchOwner();
        if (!raven.isPerched() || owner == null) return super.getRenderOffset(raven, partialTick);
        // On the wyrm, render() applies the shoulder offset in the tilted rider frame.
        Vec3 anchor = owner.getVehicle() instanceof SoulWyrmEntity
            ? owner.getPosition(partialTick) : SoulRavenEntity.shoulderPosition(owner, partialTick);
        return anchor.subtract(raven.getPosition(partialTick));
    }

    @Override public boolean shouldRender(SoulRavenEntity raven, Frustum clipping, double x, double y, double z) {
        Minecraft minecraft = Minecraft.getInstance();
        if (raven.isPerched() && raven.perchOwner() == minecraft.player && minecraft.options.getCameraType().isFirstPerson())
            return false;
        return super.shouldRender(raven, clipping, x, y, z);
    }
}
