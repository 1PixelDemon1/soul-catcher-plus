// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.event;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.companion.CompanionBrain;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.potion.Effect;
import net.minecraft.potion.EffectType;
import net.minecraft.potion.Effects;
import net.minecraft.potion.InstantEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.RegistryObject;

public final class SoulDragonBreathEffect extends InstantEffect {
    public static final DeferredRegister<Effect> EFFECTS = DeferredRegister.create(ForgeRegistries.POTIONS, SoulCatcherPlus.ID);
    public static final RegistryObject<Effect> BREATH = EFFECTS.register("soul_dragon_breath", SoulDragonBreathEffect::new);

    private SoulDragonBreathEffect() {
        super(EffectType.HARMFUL, Effects.HARM.getColor());
    }

    public static MobEntity activeCaster(AreaEffectCloudEntity cloud) {
        if (!(cloud.level instanceof ServerWorld world) || !cloud.getPersistentData().hasUUID(VanillaBossEvents.BREATH_ROOT)) return null;
        Entity source = world.getEntity(cloud.getPersistentData().getUUID(VanillaBossEvents.BREATH_ROOT));
        if (source instanceof MobEntity mob && mob.isAlive() && VanillaBossEvents.isSoulBoss(mob)
                && CompanionBrain.activeEntry(mob) != null) return mob;
        return null;
    }

    @Override public void applyInstantenousEffect(Entity source, Entity owner, LivingEntity target, int amplifier, double factor) {
        if (!(source instanceof AreaEffectCloudEntity cloud)) return;
        MobEntity caster = activeCaster(cloud);
        if (caster == null || target == caster || CompanionBrain.allied(caster, target)) return;
        // Match Instant Damage without inverting it for undead enemies.
        int damage = (int)(factor * (6 << amplifier) + 0.5);
        target.hurt(DamageSource.indirectMagic(cloud, caster), damage);
    }
}
