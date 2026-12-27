// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.event;

import dev.soulcatcherplus.SoulData;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.phys.EntityHitResult;

/** Changes are scoped to owned vanilla bosses; naturally spawned bosses keep their rules. */
public final class VanillaBossEvents {
    public static final String BREATH_ROOT = "scp_dragon_breath_root";

    public static boolean isSoulBoss(Entity entity) {
        return entity != null && (entity.getType() == net.minecraft.world.entity.EntityTypes.WITHER || entity.getType() == net.minecraft.world.entity.EntityTypes.ENDER_DRAGON)
            && CompanionBrain.isSoul(entity);
    }

    public static void breath(Entity entity) {
        if (entity instanceof AreaEffectCloud cloud
                && cloud.getOwner() instanceof Mob owner && isSoulBoss(owner))
            dev.soulcatcherplus.data.SoulNbt.putUuid(SoulData.of(cloud), BREATH_ROOT, owner.getUUID());
    }

    public static boolean allied(Mob mob, Entity entity) {
        entity = CompanionBrain.resolveTarget(entity);
        return entity == mob || CompanionBrain.allied(mob, entity);
    }
}
