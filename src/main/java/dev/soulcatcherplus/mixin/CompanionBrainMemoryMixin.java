// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import java.lang.ref.WeakReference;
import java.util.Optional;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.Memory;
import net.minecraft.entity.ai.brain.memory.MemoryModuleType;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Brain.class, remap = false)
public abstract class CompanionBrainMemoryMixin {
    @Unique private WeakReference<MobEntity> soulcatcherplus$companion;

    @Inject(method = {"tick", "func_218210_a"}, at = @At("HEAD"), remap = false)
    private void soulcatcherplus$validateTarget(ServerWorld level, LivingEntity entity, CallbackInfo callback) {
        if (!(entity instanceof MobEntity mob) || !CompanionBrain.isSoul(mob)) {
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

    @Inject(method = {"setMemoryInternal", "func_233709_b_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$rejectFriendlyTarget(MemoryModuleType<?> type, Optional<? extends Memory<?>> value,
            CallbackInfo callback) {
        if (type != MemoryModuleType.ATTACK_TARGET || soulcatcherplus$companion == null) return;
        Memory<?> memory = value.orElse(null);
        if (memory != null && memory.getValue() instanceof LivingEntity target
                && CompanionBrain.isFriendlyTarget(soulcatcherplus$companion.get(), target)) callback.cancel();
    }
}
