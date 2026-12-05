// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.companion;

import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Prefer open space, but allow soul placement inside blocks, water, and air. */
public final class SoulPlacement {
    private static final int DIRECTIONS = 16, MAX_RADIUS = 16;
    private static final int[] HEIGHT_OFFSETS = {0, 1, -1, 2, -2};

    public static Vec3 findNear(Mob mob, ServerPlayer player, Vec3 center) {
        double radius = Math.min(MAX_RADIUS, Math.max(2, Math.ceil(mob.getBbWidth() / 2) + 1));
        AABB entityBounds = mob.getBoundingBox();
        Vec3 boundsOrigin = mob.level() instanceof net.minecraft.server.level.ServerLevel level && level.getEntity(mob.getUUID()) == mob ? mob.position()
            : new Vec3((entityBounds.minX + entityBounds.maxX) * 0.5, entityBounds.minY,
                (entityBounds.minZ + entityBounds.maxZ) * 0.5);
        Vec3 fallback = null;
        for (int height : HEIGHT_OFFSETS) for (int i = 0; i < DIRECTIONS; i++) {
            double angle = i * Math.PI * 2 / DIRECTIONS;
            Vec3 point = center.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
            AABB bounds = entityBounds.move(point.subtract(boundsOrigin));
            if (bounds.minY < mob.level().getMinY() || bounds.maxY > mob.level().getMaxY() + 1.0
                    || !mob.level().getWorldBorder().isWithinBounds(bounds)
                    || !mob.level().hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                        BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) continue;
            if (fallback == null) fallback = point;
            if ((player == null || !bounds.intersects(player.getBoundingBox())) && mob.level().noCollision(mob, bounds)) return point;
        }
        return fallback;
    }

    private SoulPlacement() {}
}
