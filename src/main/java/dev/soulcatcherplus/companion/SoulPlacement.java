// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.companion;

import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Prefer open space, but allow soul placement inside blocks, water, and air. */
public final class SoulPlacement {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final int DIRECTIONS = 16, MAX_RADIUS = 16;
    private static final int[] HEIGHT_OFFSETS = {0, 1, -1, 2, -2};

    public static Vector3d findNear(MobEntity mob, ServerPlayerEntity player, Vector3d center) {
        return findNear(mob, player, center, false);
    }

    static Vector3d findForSummon(MobEntity mob, ServerPlayerEntity player, Vector3d center) {
        return findNear(mob, player, center, true);
    }

    private static Vector3d findNear(MobEntity mob, ServerPlayerEntity player, Vector3d center, boolean logFailure) {
        double radius = Math.min(MAX_RADIUS, Math.max(2, Math.ceil(mob.getBbWidth() / 2) + 1));
        AxisAlignedBB entityBounds = mob.getBoundingBox();
        Vector3d boundsOrigin = mob.position();
        if (!mob.isAddedToWorld()) {
            // Loading a snapshot can restore the old box while the entity position is reset.
            boundsOrigin = new Vector3d((entityBounds.minX + entityBounds.maxX) * 0.5, entityBounds.minY,
                (entityBounds.minZ + entityBounds.maxZ) * 0.5);
        }
        Vector3d fallback = null;
        int outsideHeight = 0, outsideBorder = 0, unloadedChunks = 0;
        int maxHeight = mob.level.getMaxBuildHeight();
        for (int height : HEIGHT_OFFSETS) for (int i = 0; i < DIRECTIONS; i++) {
            double angle = i * Math.PI * 2 / DIRECTIONS;
            Vector3d point = center.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
            AxisAlignedBB bounds = entityBounds.move(point.subtract(boundsOrigin));
            if (bounds.minY < 0 || bounds.maxY > maxHeight) {
                outsideHeight++;
                if (logFailure) LOGGER.debug("Soul summon rejected {} at {}: outside build height", mob.getType().getRegistryName(), point);
                continue;
            }
            if (!mob.level.getWorldBorder().isWithinBounds(bounds)) {
                outsideBorder++;
                if (logFailure) LOGGER.debug("Soul summon rejected {} at {}: outside world border", mob.getType().getRegistryName(), point);
                continue;
            }
            if (!mob.level.hasChunksAt(new BlockPos(bounds.minX, bounds.minY, bounds.minZ),
                    new BlockPos(bounds.maxX, bounds.maxY, bounds.maxZ))) {
                unloadedChunks++;
                if (logFailure) LOGGER.debug("Soul summon rejected {} at {}: chunk check failed", mob.getType().getRegistryName(), point);
                continue;
            }
            if (fallback == null) fallback = point;
            if ((player == null || !bounds.intersects(player.getBoundingBox())) && mob.level.noCollision(mob, bounds)) return point;
        }
        if (fallback == null && logFailure) {
            LOGGER.warn("Soul summon placement failed: type={}, dimension={}, center={}, radius={}, entityPos={}, bounds={}, "
                    + "buildHeight=0..{}, rejectedHeight={}, rejectedBorder={}, rejectedChunks={}",
                mob.getType().getRegistryName(), mob.level.dimension().location(), center, radius, mob.position(),
                mob.getBoundingBox(), maxHeight, outsideHeight, outsideBorder, unloadedChunks);
        }
        return fallback;
    }

    private SoulPlacement() {}
}
