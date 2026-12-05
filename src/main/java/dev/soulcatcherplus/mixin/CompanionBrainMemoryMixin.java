// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import java.lang.ref.WeakReference;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.ExpirableValue;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Brain.class, remap = false)
public abstract class CompanionBrainMemoryMixin {
    @Unique private WeakReference<Mob> soulcatcherplus$companion;

    @Inject(method = {"tick", "m_21865_"}, at = @At("HEAD"), remap = false)
    private void soulcatcherplus$validateTarget(ServerLevel level, LivingEntity entity, CallbackInfo callback) {
        if (!(entity instanceof Mob mob) || !CompanionBrain.isSoul(mob)) {
            soulcatcherplus$companion = null;
            return;
        }
        if (soulcatcherplus$companion == null || soulcatcherplus$companion.get() != mob)
            soulcatcherplus$companion = new WeakReference<>(mob);

        Brain<?> brain = (Brain<?>) (Object) this;
        if (brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                && CompanionBrain.isFriendlyTarget(mob, brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null)))
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    @Inject(method = {"setMemoryInternal", "m_21941_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$rejectFriendlyTarget(MemoryModuleType<?> type, Optional<? extends ExpirableValue<?>> value,
            CallbackInfo callback) {
        if (type != MemoryModuleType.ATTACK_TARGET || soulcatcherplus$companion == null) return;
        ExpirableValue<?> memory = value.orElse(null);
        if (memory != null && memory.getValue() instanceof LivingEntity target
                && CompanionBrain.isFriendlyTarget(soulcatcherplus$companion.get(), target)) callback.cancel();
    }
}
