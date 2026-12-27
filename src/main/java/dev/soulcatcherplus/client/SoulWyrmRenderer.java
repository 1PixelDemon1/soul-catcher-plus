// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.soulcatcherplus.client.model.SoulShamanModel;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.LightCoordsUtil;

public final class SoulWyrmRenderer extends SoulModelRenderer<SoulWyrmEntity> {
    private static final SoulShamanModel.Material[] MATERIALS=SoulShamanModel.Material.values();
    private final dev.soulcatcherplus.client.model.SoulWyrmModel model = new dev.soulcatcherplus.client.model.SoulWyrmModel();
    public SoulWyrmRenderer(EntityRendererProvider.Context context) { super(context, .48f); }
    @Override protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(SoulWyrmEntity wyrm, float partial) {
        return super.getBoundingBoxForCulling(wyrm, partial).inflate(SoulWyrmEntity.MODEL_LENGTH - 1);
    }
    @Override public void extractRenderState(SoulWyrmEntity entity, SoulModelState state, float partial) {
        super.extractRenderState(entity, state, partial);
        // Detached previews have no numeric ID and use the resting coil.
        state.spine = entity.level().getEntity(entity.getId()) == entity ? entity.sections(partial) : null;
        state.origin = state.spine == null ? net.minecraft.world.phys.Vec3.ZERO : entity.getPosition(partial);
        state.heading = entity.getYRot();
        state.cavities = SoulWyrmVision.sampleFor(entity, partial);
    }
    @Override public void submit(SoulModelState state, PoseStack pose, SubmitNodeCollector nodes,
            net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        super.submit(state, pose, nodes, camera);
        SoulWyrmVision.submit(state, pose, nodes);
    }
    @Override protected void submitModel(SoulModelState state, PoseStack pose, SubmitNodeCollector nodes) {
        for (var material : MATERIALS) {
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(material.texture), (frame, buffer) -> {
                model.setupAnim(state.spine, state.origin, state.bodyYaw, state.heading);
                model.render(material, poseFrom(frame), buffer, material.emissive ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords,
                    state.overlay, 1, 1, 1, 1);
            });
        }
    }
}
