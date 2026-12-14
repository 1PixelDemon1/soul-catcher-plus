// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Highlights the boundaries of nearby air pockets using only already loaded client chunks. */
@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID, value = Dist.CLIENT)
public final class SoulWyrmVision {
    // A solid wall lies between the camera and the air pockets during phasing.
    private static final RenderType CAVITY = RenderType.create("soulcatcherplus_wyrm_cavity",
        RenderSetup.builder(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(net.minecraft.resources.Identifier.fromNamespaceAndPath(SoulCatcherPlus.ID, "pipeline/wyrm_cavity"))
            .withDepthStencilState(java.util.Optional.empty())
            .withCull(false).build()).createRenderSetup());
    private static final int RADIUS = 7;
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final List<Face> FACES = new ArrayList<>();
    private static java.lang.ref.WeakReference<ClientLevel> cachedWorld = new java.lang.ref.WeakReference<>(null);
    private static BlockPos center;
    private static int sampledTick;

    record Face(BlockPos air, Direction wall, int alpha) {}

    @SubscribeEvent public static boolean overlay(net.minecraftforge.client.event.RenderBlockScreenEffectEvent.BlockOverlayEvent event) {
        return event.getPlayer().getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.isPhasing();
    }

    static List<Face> sampleFor(SoulWyrmEntity wyrm, float partial) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.getVehicle() != wyrm || !wyrm.isPhasing()
                || !client.player.isInWall()) return List.of();
        BlockPos eye = BlockPos.containing(client.player.getEyePosition(partial));
        int tick = client.player.tickCount;
        if (cachedWorld.get() != client.level || !eye.equals(center) || Math.abs(tick - sampledTick) >= 5) {
            cachedWorld = new java.lang.ref.WeakReference<>(client.level);
            center = eye;
            sampledTick = tick;
            sample(client.level, eye);
        }
        return List.copyOf(FACES);
    }

    static void submit(SoulModelState state, com.mojang.blaze3d.vertex.PoseStack pose,
            net.minecraft.client.renderer.SubmitNodeCollector nodes) {
        if (state.cavities == null || state.cavities.isEmpty()) return;
        nodes.submitCustomGeometry(pose, CAVITY,
            (frame, buffer) -> {
                for (Face face : state.cavities) drawFace(buffer, frame.pose(), state.origin, face);
            });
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
                if (world.hasChunkAt(boundary) && world.getBlockState(boundary).isSolidRender())
                    FACES.add(new Face(cell.immutable(), side, alpha));
            }
        }
    }

    private static void drawFace(com.mojang.blaze3d.vertex.VertexConsumer buffer, Matrix4f matrix, Vec3 camera, Face face) {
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

    private static void vertex(com.mojang.blaze3d.vertex.VertexConsumer buffer, Matrix4f matrix, Face face, float x, float y, float z) {
        buffer.addVertex(matrix, x, y, z).setColor(65, 224, 240, face.alpha);
    }

    private SoulWyrmVision() {}
}
