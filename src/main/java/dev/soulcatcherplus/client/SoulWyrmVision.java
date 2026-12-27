// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import com.mojang.math.Matrix4f;
import net.minecraft.world.phys.Vec3;

/** Highlights the boundaries of nearby air pockets using only already loaded client chunks. */
public final class SoulWyrmVision {
    private static final int RADIUS = 7;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final List<Face> FACES = new ArrayList<>();
    private static java.lang.ref.WeakReference<ClientLevel> cachedWorld = new java.lang.ref.WeakReference<>(null);
    private static BlockPos center;
    private static int sampledTick;

    private record Face(BlockPos air, Direction wall, int alpha) {}

    private static boolean insideRock(Minecraft client) {
        return client.level != null && client.player != null
            && client.player.getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.isPhasing() && client.player.isInWall();
    }

    public static void render(net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext event) {
        Minecraft client = Minecraft.getInstance();
        if (!insideRock(client)) {
            FACES.clear();
            cachedWorld.clear();
            return;
        }

        BlockPos eye = new BlockPos(client.player.getEyePosition(event.tickDelta()));
        int tick = client.player.tickCount;
        if (cachedWorld.get() != client.level || !eye.equals(center) || Math.abs(tick - sampledTick) >= 5) {
            cachedWorld = new java.lang.ref.WeakReference<>(client.level);
            center = eye;
            sampledTick = tick;
            sample(client.level, eye);
        }
        if (FACES.isEmpty()) return;

        Vec3 camera = client.gameRenderer.getMainCamera().getPosition();
        Matrix4f matrix = event.matrixStack().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (Face face : FACES) drawFace(buffer, matrix, camera, face);
            Tesselator.getInstance().end();
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();

            RenderSystem.disableBlend();
        }
    }

    private static void sample(ClientLevel world, BlockPos eye) {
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

    private static void drawFace(BufferBuilder buffer, Matrix4f matrix, Vec3 camera, Face face) {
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
