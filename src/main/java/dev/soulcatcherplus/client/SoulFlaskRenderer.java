// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.flask.SoulFlaskTile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class SoulFlaskRenderer implements BlockEntityRenderer<SoulFlaskTile> {
    static final ResourceLocation CONTENTS = new ResourceLocation(SoulCatcherPlus.ID, "block/soul_flask_contents");
    static final ResourceLocation INDICATOR = new ResourceLocation(SoulCatcherPlus.ID, "block/soul_flask_indicator");
    private static final int MARKS = 5;

    public SoulFlaskRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public void render(SoulFlaskTile flask, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (flask.stored() == 0 || flask.getLevel() == null) return;
        float fill = (float) flask.stored() / SoulFlaskTile.CAPACITY;
        BlockState state = flask.getBlockState();
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Vector3f.YP.rotationDegrees(-state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() - 180));

        pose.pushPose();
        pose.translate(-.5, 3.5 / 16, -.5);
        // Axis-aligned faces keep their normals as the liquid and gauge change height.
        pose.last().pose().multiply(com.mojang.math.Matrix4f.createScaleMatrix(1, fill, 1));
        drawLiquid(state, pose, buffers, light, overlay, fill);
        pose.popPose();

        // Each inset fills from its lower edge as the next thousand souls arrive.
        pose.translate(-.5, 4.25 / 16, -.5);
        float litMarks = fill * MARKS;
        for (int i = 0; i < litMarks; i++) {
            pose.pushPose();
            pose.last().pose().multiply(com.mojang.math.Matrix4f.createScaleMatrix(1, Mth.clamp(litMarks - i, .08f, 1), 1));
            drawIndicator(state, pose, buffers, overlay);
            pose.popPose();
            pose.translate(0, 1.625 / 16, 0);
        }
        pose.popPose();
    }

    private static void drawLiquid(BlockState state, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay, float fill) {
        var model = net.fabricmc.fabric.api.client.model.BakedModelManagerHelper.getModel(Minecraft.getInstance().getModelManager(), CONTENTS);
        var vertices = buffers.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet());
        // Keep the top face intact. Side UVs start at the sprite's upper edge, even on a packed atlas.
        for (var quad : model.getQuads(state, null, RandomSource.create(42))) {
            if (quad.getDirection().getAxis().isHorizontal()) {
                int[] data = quad.getVertices().clone();
                float top = quad.getSprite().getV0();
                for (int i = 5; i < data.length; i += data.length / 4) {
                    data[i] = Float.floatToRawIntBits(Mth.lerp(fill, top, Float.intBitsToFloat(data[i])));
                }
                quad = new net.minecraft.client.renderer.block.model.BakedQuad(data, quad.getTintIndex(),
                    quad.getDirection(), quad.getSprite(), quad.isShade());
            }
            vertices.putBulkData(pose.last(), quad, 1, 1, 1, light, overlay);
        }
    }

    private static void drawIndicator(BlockState state, PoseStack pose,
            MultiBufferSource buffers, int overlay) {
        var minecraft = Minecraft.getInstance();
        var vertices = buffers.getBuffer(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet());
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), vertices, state,
            net.fabricmc.fabric.api.client.model.BakedModelManagerHelper.getModel(minecraft.getModelManager(), INDICATOR), 1, 1, 1, LightTexture.FULL_BRIGHT, overlay);
    }
}
