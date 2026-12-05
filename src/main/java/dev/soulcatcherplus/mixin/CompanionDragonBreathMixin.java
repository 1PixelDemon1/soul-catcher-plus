// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.event.SoulDragonBreathEffect;
import dev.soulcatcherplus.event.VanillaBossEvents;
import java.util.List;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leave cloud ticking to vanilla and change only the effect carried by soul breath. */
@Mixin(value = AreaEffectCloudEntity.class, remap = false)
public abstract class CompanionDragonBreathMixin {
    @Shadow(remap = true) @Final private List<EffectInstance> effects;

    @Inject(method = {"tick", "func_70071_h_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$validateBreath(CallbackInfo callback) {
        AreaEffectCloudEntity cloud = (AreaEffectCloudEntity)(Object)this;
        if (cloud.level.isClientSide || !cloud.getPersistentData().hasUUID(VanillaBossEvents.BREATH_ROOT)) return;
        if (SoulDragonBreathEffect.activeCaster(cloud) == null) {
            cloud.remove();
            callback.cancel();
            return;
        }
        for (int i = 0; i < effects.size(); i++) {
            EffectInstance effect = effects.get(i);
            if (effect.getEffect() == Effects.HARM) {
                effects.set(i, new EffectInstance(SoulDragonBreathEffect.BREATH.get(), effect.getDuration(),
                    effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
            }
        }
    }
}
