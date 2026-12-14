// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;

/** Highlights the boundaries of nearby air pockets using only already loaded client chunks. */
@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID, value = Dist.CLIENT)
public final class SoulWyrmVision {
    private static final int RADIUS = 7;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final List<Face> FACES = new ArrayList<>();
    private static ClientWorld cachedWorld;
    private static BlockPos center;
    private static int sampledTick;

    @com.github.bsideup.jabel.Desugar
    private record Face(BlockPos air, Direction wall, int alpha) {}

    private static boolean insideRock(Minecraft client) {
        return client.level != null && client.player != null
            && client.player.getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.isPhasing() && client.player.isInWall();
    }

    @SubscribeEvent public static void render(RenderWorldLastEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (!insideRock(client)) {
            FACES.clear();
            cachedWorld = null;
            return;
        }

        BlockPos eye = new BlockPos(client.player.getEyePosition(event.getPartialTicks()));
        int tick = client.player.tickCount;
        if (cachedWorld != client.level || !eye.equals(center) || Math.abs(tick - sampledTick) >= 5) {
            cachedWorld = client.level;
            center = eye;
            sampledTick = tick;
            sample(cachedWorld, eye);
        }
        if (FACES.isEmpty()) return;

        Vector3d camera = client.gameRenderer.getMainCamera().getPosition();
        Matrix4f matrix = event.getMatrixStack().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableTexture();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            BufferBuilder buffer = Tessellator.getInstance().getBuilder();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            for (Face face : FACES) drawFace(buffer, matrix, camera, face);
            Tessellator.getInstance().end();
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.enableTexture();
            RenderSystem.disableBlend();
        }
    }

    private static void sample(ClientWorld world, BlockPos eye) {
        FACES.clear();
        BlockPos low = eye.offset(-RADIUS, -RADIUS, -RADIUS);
        BlockPos high = eye.offset(RADIUS, RADIUS, RADIUS);
        for (BlockPos cell : BlockPos.betweenClosed(low, high)) {
            double distance = cell.distSqr(eye);
            if (distance > RADIUS * RADIUS || !world.hasChunkAt(cell) || !world.getBlockState(cell).isAir()) continue;
            int alpha = 18 + (int)(47 * (1 - Math.sqrt(distance) / RADIUS));
            for (Direction side : DIRECTIONS) {
                BlockPos boundary = cell.relative(side);
                if (world.hasChunkAt(boundary) && world.getBlockState(boundary).isSolidRender(world, boundary))
                    FACES.add(new Face(cell.immutable(), side, alpha));
            }
        }
    }

    private static void drawFace(BufferBuilder buffer, Matrix4f matrix, Vector3d camera, Face face) {
        float x = (float)(face.air.getX() - camera.x);
        float y = (float)(face.air.getY() - camera.y);
        float z = (float)(face.air.getZ() - camera.z);
        switch (face.wall.getAxis()) {
            case X:
                x += face.wall == Direction.EAST ? .998f : .002f;
                vertex(buffer, matrix, face, x, y, z);
                vertex(buffer, matrix, face, x, y + 1, z);
                vertex(buffer, matrix, face, x, y + 1, z + 1);
                vertex(buffer, matrix, face, x, y, z + 1);
                break;
            case Y:
                y += face.wall == Direction.UP ? .998f : .002f;
                vertex(buffer, matrix, face, x, y, z);
                vertex(buffer, matrix, face, x, y, z + 1);
                vertex(buffer, matrix, face, x + 1, y, z + 1);
                vertex(buffer, matrix, face, x + 1, y, z);
                break;
            case Z:
                z += face.wall == Direction.SOUTH ? .998f : .002f;
                vertex(buffer, matrix, face, x, y, z);
                vertex(buffer, matrix, face, x + 1, y, z);
                vertex(buffer, matrix, face, x + 1, y + 1, z);
                vertex(buffer, matrix, face, x, y + 1, z);
                break;
        }
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, Face face, float x, float y, float z) {
        buffer.vertex(matrix, x, y, z).color(65, 224, 240, face.alpha).endVertex();
    }

    private SoulWyrmVision() {}
}
