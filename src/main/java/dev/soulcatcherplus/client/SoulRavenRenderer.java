// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.soulcatcherplus.client.model.SoulRavenModel;
import dev.soulcatcherplus.entity.SoulRavenEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;

public final class SoulRavenRenderer extends SoulModelRenderer<SoulRavenEntity> {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("soulcatcherplus","textures/entity/soul_raven.png");
    private static final Identifier EYES=Identifier.fromNamespaceAndPath("soulcatcherplus","textures/entity/soul_raven_eyes.png");
    private static final Identifier ALTERNATE = Identifier.fromNamespaceAndPath("soulcatcherplus", "textures/entity/soul_long_tailed_tit.png");
    private final SoulRavenModel model = new SoulRavenModel(false);
    private final SoulRavenModel tit = new SoulRavenModel(true);
    public SoulRavenRenderer(EntityRendererProvider.Context context) { super(context,.13f); }
    @Override public void extractRenderState(SoulRavenEntity entity,SoulModelState state,float partial) {
        super.extractRenderState(entity,state,partial);
        state.alternateForm = entity.isLongTailedTit();state.flight=entity.getFlightBlend(partial);
        state.mountedShoulder = null;
        Player owner = entity.isPerched() ? entity.perchOwner() : null;
        if (owner != null) {
            var shoulder = SoulRavenEntity.shoulderPosition(owner, partial);
            if (owner.getVehicle() instanceof SoulWyrmEntity wyrm) {
                // Apply the shoulder offset after the same saddle rotation used by the rider.
                shoulder = owner.getPosition(partial);
                state.bodyYaw = mountedBodyYaw(owner, wyrm, partial);
                state.mountedShoulder = SoulRavenEntity.shoulderOffset(owner, state.bodyYaw);
            }
            state.x=shoulder.x;state.y=shoulder.y;state.z=shoulder.z;
        }
    }
    // LivingEntityRenderer bases seated body yaw on the mount and limits the head turn.
    private static float mountedBodyYaw(Player owner, SoulWyrmEntity wyrm, float partialTick) {
        float head = Mth.rotLerp(partialTick, owner.yHeadRotO, owner.yHeadRot);
        float mount = Mth.rotLerp(partialTick, wyrm.yBodyRotO, wyrm.yBodyRot);
        float turn = Mth.clamp(Mth.wrapDegrees(head - mount), -85f, 85f);
        return head - turn + (Math.abs(turn) > 50f ? turn * .2f : 0);
    }
    @Override public boolean shouldRender(SoulRavenEntity raven,net.minecraft.client.renderer.culling.Frustum clipping,
            double x,double y,double z,float partial) {
        var client=net.minecraft.client.Minecraft.getInstance();
        if(raven.isPerched() && raven.perchOwner()==client.player && client.options.getCameraType().isFirstPerson()) return false;
        return super.shouldRender(raven,clipping,x,y,z,partial);
    }
    @Override protected void submitModel(SoulModelState state, PoseStack pose, SubmitNodeCollector nodes) {
        SoulRavenModel active = state.alternateForm ? tit : model;
        Identifier texture = state.alternateForm ? ALTERNATE : TEXTURE;
        for (var material : SoulRavenModel.Material.values()) {
            int light = material == SoulRavenModel.Material.EMISSIVE ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (frame, buffer) -> {
                active.setupAnim(state.flight, state.ageInTicks, state.headYaw, state.pitch);
                active.render(material, poseFrom(frame), buffer, light, state.overlay, 1, 1, 1, 1);
            });
        }
    }
}
