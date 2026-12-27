// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.event.SoulDragonBreathEffect;
import dev.soulcatcherplus.event.VanillaBossEvents;
import java.util.List;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leave cloud ticking to vanilla and change only the effect carried by soul breath. */
@Mixin(value = AreaEffectCloud.class, remap = false)
public abstract class CompanionDragonBreathMixin {
    @Shadow private PotionContents potionContents;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private void soulcatcherplus$validateBreath(CallbackInfo callback) {
        AreaEffectCloud cloud = (AreaEffectCloud)(Object)this;
        if (cloud.level().isClientSide() || !dev.soulcatcherplus.data.SoulNbt.hasUuid(dev.soulcatcherplus.SoulData.of(cloud), VanillaBossEvents.BREATH_ROOT)) return;
        if (SoulDragonBreathEffect.activeCaster(cloud) == null) {
            cloud.discard();
            callback.cancel();
            return;
        }
        var replacement = new java.util.ArrayList<MobEffectInstance>();
        boolean changed = false;
        for (MobEffectInstance effect : potionContents.getAllEffects()) {
            if (effect.getEffect().equals(MobEffects.INSTANT_DAMAGE)) {
                replacement.add(new MobEffectInstance(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.wrapAsHolder(SoulDragonBreathEffect.BREATH.get()), effect.getDuration(),
                    effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
                changed = true;
            } else replacement.add(effect);
        }
        if (changed) cloud.setPotionContents(new PotionContents(java.util.Optional.empty(),
            potionContents.customColor(), replacement, potionContents.customName()));
    }
}
