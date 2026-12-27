// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.event;

import net.minecraft.core.registries.BuiltInRegistries;
import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulData;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.InstantenousMobEffect;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;

public final class SoulDragonBreathEffect extends InstantenousMobEffect {
    public static final SoulRegistry.Entry<MobEffect> BREATH = SoulRegistry.register(BuiltInRegistries.MOB_EFFECT, "soul_dragon_breath", SoulDragonBreathEffect::new);

    private SoulDragonBreathEffect() {
        super(MobEffectCategory.HARMFUL, MobEffects.HARM.getColor());
    }

    public static Mob activeCaster(AreaEffectCloud cloud) {
        if (!(cloud.level() instanceof ServerLevel world) || !SoulData.of(cloud).hasUUID(VanillaBossEvents.BREATH_ROOT)) return null;
        Entity source = world.getEntity(SoulData.of(cloud).getUUID(VanillaBossEvents.BREATH_ROOT));
        if (source instanceof Mob mob && mob.isAlive() && VanillaBossEvents.isSoulBoss(mob)
                && CompanionBrain.activeEntry(mob) != null) return mob;
        return null;
    }

    @Override public void applyInstantenousEffect(Entity source, Entity owner, LivingEntity target, int amplifier, double factor) {
        if (!(source instanceof AreaEffectCloud cloud)) return;
        Mob caster = activeCaster(cloud);
        if (caster == null || target == caster || CompanionBrain.allied(caster, target)) return;
        // Match Instant Damage without inverting it for undead enemies.
        int damage = (int)(factor * (6 << amplifier) + 0.5);
        target.hurt(caster.damageSources().indirectMagic(cloud, caster), damage);
    }

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
