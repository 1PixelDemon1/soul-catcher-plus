// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.CompanionBrain;
import java.lang.ref.WeakReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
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

    @Inject(method = "tick", at = @At("HEAD"), remap = false)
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

    @Inject(method = "setMemoryInternal(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;Ljava/lang/Object;)V",
        at = @At("HEAD"), cancellable = true)
    private void soulcatcherplus$rejectFriendlyTarget(MemoryModuleType<?> type, Object value, CallbackInfo callback) {
        if (soulcatcherplus$isFriendlyMemory(type, value)) callback.cancel();
    }

    @Inject(method = "setMemoryInternal(Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;Ljava/lang/Object;J)V",
        at = @At("HEAD"), cancellable = true)
    private void soulcatcherplus$rejectTimedFriendlyTarget(MemoryModuleType<?> type, Object value, long ttl,
            CallbackInfo callback) {
        if (soulcatcherplus$isFriendlyMemory(type, value)) callback.cancel();
    }

    @Unique private boolean soulcatcherplus$isFriendlyMemory(MemoryModuleType<?> type, Object value) {
        return type == MemoryModuleType.ATTACK_TARGET && value instanceof LivingEntity target
            && soulcatcherplus$companion != null && CompanionBrain.isFriendlyTarget(soulcatcherplus$companion.get(), target);
    }
}
