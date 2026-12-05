// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.event.SoulDragonBreathEffect;
import dev.soulcatcherplus.event.VanillaBossEvents;
import java.util.List;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leave cloud ticking to vanilla and change only the effect carried by soul breath. */
@Mixin(value = AreaEffectCloud.class, remap = false)
public abstract class CompanionDragonBreathMixin {
    @Shadow(remap = true) @Final private List<MobEffectInstance> effects;

    @Inject(method = {"tick", "m_8119_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$validateBreath(CallbackInfo callback) {
        AreaEffectCloud cloud = (AreaEffectCloud)(Object)this;
        if (cloud.level().isClientSide || !cloud.getPersistentData().hasUUID(VanillaBossEvents.BREATH_ROOT)) return;
        if (SoulDragonBreathEffect.activeCaster(cloud) == null) {
            cloud.discard();
            callback.cancel();
            return;
        }
        for (int i = 0; i < effects.size(); i++) {
            MobEffectInstance effect = effects.get(i);
            if (effect.getEffect() == MobEffects.HARM) {
                effects.set(i, new MobEffectInstance(SoulDragonBreathEffect.BREATH.get(), effect.getDuration(),
                    effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
            }
        }
    }
}
