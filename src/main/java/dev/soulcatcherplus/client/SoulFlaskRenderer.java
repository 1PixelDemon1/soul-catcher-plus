// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.flask.SoulFlasks;
import dev.soulcatcherplus.flask.SoulFlaskTile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.block.BlockState;

public final class SoulFlaskRenderer extends TileEntityRenderer<SoulFlaskTile> {
    static final ResourceLocation CONTENTS = new ResourceLocation(SoulCatcherPlus.ID, "block/soul_flask_contents");
    static final ResourceLocation INDICATOR = new ResourceLocation(SoulCatcherPlus.ID, "block/soul_flask_indicator");
    private static final int MARKS = 5;

    public SoulFlaskRenderer(TileEntityRendererDispatcher dispatcher) { super(dispatcher); }

    @Override public void render(SoulFlaskTile flask, float partialTick, MatrixStack pose,
            IRenderTypeBuffer buffers, int light, int overlay) {
        if (flask.stored() == 0 || flask.getLevel() == null) return;
        float fill = (float) flask.stored() / SoulFlaskTile.CAPACITY;
        BlockState state = flask.getBlockState();
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Vector3f.YP.rotationDegrees(-state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() - 180));

        pose.pushPose();
        pose.translate(-.5, 3.5 / 16, -.5);
        // Axis-aligned faces keep their normals as the liquid and gauge change height.
        pose.last().pose().multiply(Matrix4f.createScaleMatrix(1, fill, 1));
        drawLiquid(state, pose, buffers, light, overlay, fill);
        pose.popPose();

        // Each inset fills from its lower edge as the next thousand souls arrive.
        pose.translate(-.5, 4.25 / 16, -.5);
        float litMarks = fill * MARKS;
        for (int i = 0; i < litMarks; i++) {
            pose.pushPose();
            pose.last().pose().multiply(Matrix4f.createScaleMatrix(1, MathHelper.clamp(litMarks - i, .08f, 1), 1));
            drawIndicator(state, pose, buffers, overlay);
            pose.popPose();
            pose.translate(0, 1.625 / 16, 0);
        }
        pose.popPose();
    }

    private static void drawLiquid(BlockState state, MatrixStack pose, IRenderTypeBuffer buffers,
            int light, int overlay, float fill) {
        var model = Minecraft.getInstance().getModelManager().getModel(CONTENTS);
        var vertices = buffers.getBuffer(RenderType.entityTranslucentCull(AtlasTexture.LOCATION_BLOCKS));
        for (var quad : model.getQuads(state, null, new java.util.Random(42))) {
            if (quad.getDirection().getAxis().isHorizontal()) quad = cropSide(quad, fill);
            vertices.putBulkData(pose.last(), quad, 1, 1, 1, light, overlay);
        }
    }

    private static BakedQuad cropSide(BakedQuad quad, float fill) {
        // BLOCK vertex format: XYZ, color, U, V, light, normal. Keep the shared model untouched.
        int[] data = quad.getVertices().clone();
        float top = quad.getSprite().getV0();
        for (int i = 5; i < data.length; i += data.length / 4) {
            float v = Float.intBitsToFloat(data[i]);
            data[i] = Float.floatToRawIntBits(MathHelper.lerp(fill, top, v));
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    private static void drawIndicator(BlockState state, MatrixStack pose, IRenderTypeBuffer buffers, int overlay) {
        var minecraft = Minecraft.getInstance();
        var vertices = buffers.getBuffer(RenderType.entityTranslucentCull(AtlasTexture.LOCATION_BLOCKS));
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), vertices, state,
            minecraft.getModelManager().getModel(INDICATOR), 1, 1, 1, 0xF000F0, overlay);
    }
}
