// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.event.VanillaBossEvents;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.world.end.DragonFightManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The End encounter must not adopt or delete a companion when searching for its real boss. */
@Mixin(value = DragonFightManager.class, remap = false)
public abstract class CompanionDragonFightMixin {
    @ModifyVariable(method = {"scanState", "func_210827_g", "findOrCreateDragon", "func_210828_h"},
        at = @At("STORE"), ordinal = 0, remap = false, require = 2)
    private List<EnderDragonEntity> soulcatcherplus$realDragons(List<EnderDragonEntity> dragons) {
        return dragons.stream().filter(dragon -> !VanillaBossEvents.isSoulBoss(dragon)).collect(Collectors.toList());
    }
}
