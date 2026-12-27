// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.event.VanillaBossEvents;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The End encounter must not adopt or delete a companion when searching for its real boss. */
@Mixin(value = EndDragonFight.class)
public abstract class CompanionDragonFightMixin {
    @ModifyVariable(method = {"scanState", "findOrCreateDragon"},
        at = @At("STORE"), ordinal = 0, require = 2)
    private List<EnderDragon> soulcatcherplus$realDragons(List<EnderDragon> dragons) {
        return dragons.stream().filter(dragon -> !VanillaBossEvents.isSoulBoss(dragon)).collect(Collectors.toList());
    }
}
