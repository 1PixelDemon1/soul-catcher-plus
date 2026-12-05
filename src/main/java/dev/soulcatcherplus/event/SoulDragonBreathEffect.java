// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.event;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.InstantaneousMobEffect;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SoulDragonBreathEffect extends InstantaneousMobEffect {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, SoulCatcherPlus.ID);
    public static final RegistryObject<MobEffect> BREATH = EFFECTS.register("soul_dragon_breath", SoulDragonBreathEffect::new);

    private SoulDragonBreathEffect() {
        super(MobEffectCategory.HARMFUL, MobEffects.INSTANT_DAMAGE.value().getColor());
    }

    public static Mob activeCaster(AreaEffectCloud cloud) {
        if (!(cloud.level() instanceof ServerLevel world) || !dev.soulcatcherplus.data.SoulNbt.hasUuid(cloud.getPersistentData(), VanillaBossEvents.BREATH_ROOT)) return null;
        Entity source = world.getEntity(dev.soulcatcherplus.data.SoulNbt.uuid(cloud.getPersistentData(), VanillaBossEvents.BREATH_ROOT));
        if (source instanceof Mob mob && mob.isAlive() && VanillaBossEvents.isSoulBoss(mob)
                && CompanionBrain.activeEntry(mob) != null) return mob;
        return null;
    }

    @Override public void applyInstantaneousEffect(ServerLevel level, Entity source, Entity owner, LivingEntity target, int amplifier, double factor) {
        if (!(source instanceof AreaEffectCloud cloud)) return;
        Mob caster = activeCaster(cloud);
        if (caster == null || target == caster || CompanionBrain.allied(caster, target)) return;
        // Match Instant Damage without inverting it for undead enemies.
        int damage = (int)(factor * (6 << amplifier) + 0.5);
        target.hurtServer(level, caster.damageSources().indirectMagic(cloud, caster), damage);
    }
}
