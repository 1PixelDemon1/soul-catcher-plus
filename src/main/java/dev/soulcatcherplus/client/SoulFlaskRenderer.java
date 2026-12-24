// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.flask.SoulFlaskTile;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

final class SoulFlaskRenderer implements BlockEntityRenderer<SoulFlaskTile, SoulFlaskRenderer.State> {
    private static final Identifier LIQUID = texture("vortex");
    private static final Identifier MARK = texture("soul_cyan");
    private static final int FRAMES = 32;
    private static final float HALF = 5.19f, BASE = 3.5f;

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(SoulCatcherPlus.ID, "textures/block/soul_flask/" + name + ".png");
    }

    SoulFlaskRenderer(BlockEntityRendererProvider.Context context) {}

    static final class State extends BlockEntityRenderState {
        float fill, yaw;
        int frame;
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(SoulFlaskTile tile, State state, float partial, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderState.extractBase(tile, state, breaking);
        state.fill = (float)tile.stored() / SoulFlaskTile.CAPACITY;
        state.frame = tile.getLevel() == null ? 0 : (int)(tile.getLevel().getGameTime() / 2 % FRAMES);
        state.yaw = tile.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        float fill = state.fill;
        if (fill <= 0) return;
        float top = BASE + 8.95f * fill;
        float v = state.frame / (float)FRAMES;
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.rotate(Axis.YP.rotationDegrees(-state.yaw - 180));
        pose.scale(1f / 16, 1f / 16, 1f / 16);
        nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentCull(LIQUID), (frame, buffer) -> {
            float end = v + 1f / FRAMES;
            vertex(frame, buffer, -HALF, top, -HALF, 0, v, light, true);
            vertex(frame, buffer, -HALF, top, HALF, 0, end, light, true);
            vertex(frame, buffer, HALF, top, HALF, 1, end, light, true);
            vertex(frame, buffer, HALF, top, -HALF, 1, v, light, true);
        });
        nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentCull(MARK), (frame, buffer) -> {
            for (int i = 0; i < fill * 5; i++) {
                float bottom = 4.25f + i * 1.625f;
                side(frame, buffer, 4.5f, 5.5f, -6.22f, bottom, bottom + Mth.clamp(fill * 5 - i, .08f, 1),
                    0, 1, LightCoordsUtil.FULL_BRIGHT);
            }
        });
        for (int i = 0; i < 4; i++) {
            nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucentCull(LIQUID), (frame, buffer) ->
                side(frame, buffer, -HALF, HALF, -HALF, BASE, top, v, v + fill * .8625f / FRAMES, light));
            pose.rotate(Axis.YP.rotationDegrees(90));
        }
        pose.popPose();
    }

    private static void side(PoseStack.Pose frame, VertexConsumer buffer, float x0, float x1, float z,
            float bottom, float top, float v, float end, int light) {
        vertex(frame, buffer, x0, bottom, z, 1, end, light, false);
        vertex(frame, buffer, x0, top, z, 1, v, light, false);
        vertex(frame, buffer, x1, top, z, 0, v, light, false);
        vertex(frame, buffer, x1, bottom, z, 0, end, light, false);
    }

    private static void vertex(PoseStack.Pose frame, VertexConsumer buffer, float x, float y, float z,
            float u, float v, int light, boolean up) {
        buffer.addVertex(frame, x, y, z).setColor(-1).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(frame, 0, up ? 1 : 0, up ? 0 : -1);
    }
}
