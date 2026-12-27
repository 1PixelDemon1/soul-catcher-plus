// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.companion;

import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Prefer open space, but allow soul placement inside blocks, water, and air. */
public final class SoulPlacement {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final int DIRECTIONS = 16, MAX_RADIUS = 16;
    private static final int[] HEIGHT_OFFSETS = {0, 1, -1, 2, -2};

    public static Vec3 findNear(Mob mob, ServerPlayer player, Vec3 center) {
        return findNear(mob, player, center, false);
    }

    static Vec3 findForSummon(Mob mob, ServerPlayer player, Vec3 center) {
        return findNear(mob, player, center, true);
    }

    private static Vec3 findNear(Mob mob, ServerPlayer player, Vec3 center, boolean logFailure) {
        double radius = Math.min(MAX_RADIUS, Math.max(2, Math.ceil(mob.getBbWidth() / 2) + 1));
        AABB entityBounds = mob.getBoundingBox();
        Vec3 boundsOrigin = mob.position();
        if (!(mob.level.getEntity(mob.getId()) == mob)) {
            // Loading a snapshot can restore the old box while the entity position is reset.
            boundsOrigin = new Vec3((entityBounds.minX + entityBounds.maxX) * 0.5, entityBounds.minY,
                (entityBounds.minZ + entityBounds.maxZ) * 0.5);
        }
        Vec3 fallback = null;
        int outsideHeight = 0, outsideBorder = 0, unloadedChunks = 0;
        int maxHeight = mob.level.getMaxBuildHeight();
        for (int height : HEIGHT_OFFSETS) for (int i = 0; i < DIRECTIONS; i++) {
            double angle = i * Math.PI * 2 / DIRECTIONS;
            Vec3 point = center.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
            AABB bounds = entityBounds.move(point.subtract(boundsOrigin));
            if (bounds.minY < 0 || bounds.maxY > maxHeight) {
                outsideHeight++;
                if (logFailure) LOGGER.debug("Soul summon rejected {} at {}: outside build height", net.minecraft.core.Registry.ENTITY_TYPE.getKey(mob.getType()), point);
                continue;
            }
            if (!mob.level.getWorldBorder().isWithinBounds(bounds)) {
                outsideBorder++;
                if (logFailure) LOGGER.debug("Soul summon rejected {} at {}: outside world border", net.minecraft.core.Registry.ENTITY_TYPE.getKey(mob.getType()), point);
                continue;
            }
            if (!mob.level.hasChunksAt(new BlockPos(bounds.minX, bounds.minY, bounds.minZ),
                    new BlockPos(bounds.maxX, bounds.maxY, bounds.maxZ))) {
                unloadedChunks++;
                if (logFailure) LOGGER.debug("Soul summon rejected {} at {}: chunk check failed", net.minecraft.core.Registry.ENTITY_TYPE.getKey(mob.getType()), point);
                continue;
            }
            if (fallback == null) fallback = point;
            if ((player == null || !bounds.intersects(player.getBoundingBox())) && mob.level.noCollision(mob, bounds)) return point;
        }
        if (fallback == null && logFailure) {
            LOGGER.warn("Soul summon placement failed: type={}, dimension={}, center={}, radius={}, entityPos={}, bounds={}, "
                    + "buildHeight=0..{}, rejectedHeight={}, rejectedBorder={}, rejectedChunks={}",
                net.minecraft.core.Registry.ENTITY_TYPE.getKey(mob.getType()), mob.level.dimension().location(), center, radius, mob.position(),
                mob.getBoundingBox(), maxHeight, outsideHeight, outsideBorder, unloadedChunks);
        }
        return fallback;
    }

    private SoulPlacement() {}
}
