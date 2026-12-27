// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.event;

import dev.soulcatcherplus.SoulData;
import dev.soulcatcherplus.entity.SoulWyrmEntity;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.api.*;
import dev.soulcatcherplus.companion.*;
import dev.soulcatcherplus.data.*;
import dev.soulcatcherplus.entity.SoulRemnant;
import dev.soulcatcherplus.enchantment.SoulEnchantments;
import dev.soulcatcherplus.network.SoulNetwork;
import dev.soulcatcherplus.item.SoulScroll;
import dev.soulcatcherplus.item.SoulMedium;
import dev.soulcatcherplus.item.SoulSeal;
import dev.soulcatcherplus.pylon.PylonSouls;
import java.util.UUID;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class SoulEvents {
    public static void register() {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) SoulService.recallAll(player);
        });
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register(
            (dispatcher, context, environment) -> SoulCommands.register(dispatcher));
        net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.SERVER_DATA)
            .registerReloadListener(net.minecraft.resources.Identifier.fromNamespaceAndPath(SoulCatcherPlus.ID, "profiles"), new SoulProfiles());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(dev.soulcatcherplus.DebugSoulCollection::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(dev.soulcatcherplus.DebugSoulCollection::stopped);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            dev.soulcatcherplus.integration.PatchouliGuide.login(handler.player);
            dev.soulcatcherplus.advancement.SoulAdvancements.checkSlots(handler.player);
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (handler.player.getVehicle() instanceof SoulWyrmEntity) handler.player.stopRiding();
        });
        net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents.START_TRACKING.register((target, player) -> {
            if (target instanceof Mob mob) SoulMinions.tryInherit(mob);
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(
            (player, origin, destination) -> SoulService.recallAll(player));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register(SoulEvents::join);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_UNLOAD.register(SoulEvents::leave);
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, world, hand, target, hit) ->
            CompanionBrain.isProtectedSoul(player, target) ? InteractionResult.FAIL : InteractionResult.PASS);
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
            var stack = player.getItemInHand(hand);
            var item = stack.getItem();
            if (player.isSpectator() || (!(item instanceof SoulSeal) && !SoulMedium.worksWith(stack))
                    || !(CompanionBrain.resolveTarget(target) instanceof LivingEntity living)) return InteractionResult.PASS;
            return item instanceof SoulSeal ? item.interactLivingEntity(stack, player, living, hand)
                : SoulMedium.interact(stack, player, living);
        });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            var state = world.getBlockState(hit.getBlockPos());
            if (player.isSecondaryUseActive() && player.getItemInHand(hand).getItem() instanceof dev.soulcatcherplus.item.SoulCage
                    && state.is(dev.soulcatcherplus.flask.SoulFlasks.BLOCK.get())) return state.useItemOn(player.getItemInHand(hand), world, player, hand, hit);
            return InteractionResult.PASS;
        });
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, world, hand) -> {
            var stack = player.getItemInHand(hand);
            if (player.isCreative() && stack.getItem() instanceof SoulScroll scroll) return scroll.use(world, player, hand);
            return InteractionResult.PASS;
        });
    }

    private static ServerPlayer creditedPlayer(Entity source) {
        if (source instanceof ServerPlayer player) return player;
        if (source != null && CompanionBrain.isSoul(source))
            return source.level().getServer().getPlayerList().getPlayer(CompanionBrain.owner(source));
        return null;
    }
    public static void death(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof Mob mob) || mob.level().isClientSide()) return;
        SoulMinions.tryInherit(mob);
        if (CompanionBrain.isSoul(mob)) {
            SoulNetwork.dissolve(mob);
            if (!SoulMinions.isMinion(mob)) endCompanion(mob);
            return;
        }
        Entity killer = source.getEntity();
        if (source.getDirectEntity() instanceof dev.soulcatcherplus.entity.SoulBoltEntity bolt
                && bolt.getOwner() instanceof ServerPlayer shooter) {
            killer = shooter;
        }
        if (killer instanceof Mob attacker) SoulMinions.tryInherit(attacker);
        Mob guard = killer instanceof Mob attacker && dev.soulcatcherplus.pylon.PylonSouls.isPylon(attacker) ? attacker : null;
        if (guard != null) dev.soulcatcherplus.pylon.PylonSouls.creditVictory(guard, mob);
        else {
            ServerPlayer credited = creditedPlayer(killer);
            if (credited != null) SoulCages.credit(credited, SoulEnchantments.victoryEnergy(credited, SoulProfiles.get(mob).energy()));
        }
        CompoundTag tag = dev.soulcatcherplus.SoulData.of(mob);
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel world)
                || !dev.soulcatcherplus.data.SoulNbt.hasUuid(tag, "scp_mark_owner")
                || tag.getLongOr("scp_mark_until", 0L) < world.getServer().overworld().getGameTime()
                || !SoulProfiles.get(mob).enabled()) return;
        ServerPlayer player = world.getServer().getPlayerList().getPlayer(dev.soulcatcherplus.data.SoulNbt.uuid(tag, "scp_mark_owner"));
        if (player == null) return;
        SoulAdapter adapter = SoulAdapters.get(mob);
        if (!adapter.canCapture(mob, player) || SoulEvent.cancelled(new SoulEvent.Capture(player, mob))) return;
        try {
            SoulEntry soul = new SoulEntry(UUID.randomUUID(), mob.getType().builtInRegistryHolder().key().identifier().toString(),
                mob.getName().getString(), SoulSnapshots.sanitize(adapter.capture(mob)), mob.getMaxHealth());
            SoulRemnant remnant = SoulCatcherPlus.REMNANT.get().create(world, net.minecraft.world.entity.EntitySpawnReason.LOAD);
            if (remnant != null) {
                remnant.initialize(player, soul); remnant.snapTo(mob.getX(), Math.max(world.getMinY(), mob.getY()) + 0.5, mob.getZ());
                world.addFreshEntity(remnant);
            }
        } catch (RuntimeException error) {
            org.apache.logging.log4j.LogManager.getLogger().error("Failed soul capture: {}", mob.getType(), error);
            SoulService.message(player, "unsupported");
        }
    }
    public static boolean tick(LivingEntity entity) {
        if (entity instanceof ServerPlayer owner && owner.tickCount % 10 == 0)
            dev.soulcatcherplus.advancement.SoulAdvancements.checkSlots(owner);
        if (entity instanceof ServerPlayer player) SoulService.tickTeleport(player);
        if (!(entity instanceof Mob mob) || mob.level().isClientSide()) return false;
        if (mob.tickCount % 5 == 0) SoulMinions.tryInherit(mob);
        if (SoulMinions.isMinion(mob)) {
            if (!SoulMinions.tick(mob)) return true;
        } else if (CompanionBrain.isSoul(mob)) CompanionBrain.tick(mob);
        else if (mob.tickCount % 10 == 0 && dev.soulcatcherplus.data.SoulNbt.hasUuid(dev.soulcatcherplus.SoulData.of(mob), "scp_mark_owner")
                && dev.soulcatcherplus.SoulData.of(mob).getLongOr("scp_mark_until", 0L) >= mob.level().getServer().overworld().getGameTime())
            ((net.minecraft.server.level.ServerLevel) mob.level()).sendParticles(ParticleTypes.SOUL,
                mob.getX(), mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(), 1, 0.1, 0.05, 0.1, 0);
            return false;
    }
    private static void join(Entity entity, ServerLevel level) {
        VanillaBossEvents.breath(entity);
        if (!(entity instanceof Mob mob)) return;
        boolean loaded = ((SoulData) mob).soulcatcherplus$loaded();
        SoulMinions.inheritOnJoin(mob, loaded);
        if (!CompanionBrain.isSoul(mob)) return;
        if (CompanionBrain.activeEntry(mob) == null) {
            // Register a stale loaded raven's native passengers before the brain discards it.
            // Its normal remove path then releases the real cargo instead of losing saved loot.
            if (!(mob instanceof dev.soulcatcherplus.entity.SoulRavenEntity) || mob.getPassengers().isEmpty())
                mob.discard();
            return;
        }
        if (SoulMinions.isMinion(mob)) SoulMinions.configure(mob);
        else if (loaded) SoulAdapters.get(mob).configureCompanion(mob);
        SoulNames.update(mob);
        SoulBossBars.suppress(mob);
    }
    private static void leave(Entity entity, ServerLevel level) {
        if (!(entity instanceof Mob mob) || level.isClientSide()
                || !CompanionBrain.isSoul(mob) || SoulMinions.isMinion(mob)) return;
        if (SoulSpawnContext.wasDestroyed(mob)) endCompanion(mob);
    }
    private static void endCompanion(Mob mob) {
        if (dev.soulcatcherplus.pylon.PylonSouls.isPylon(mob)) {
            dev.soulcatcherplus.pylon.PylonSouls.ended(mob);
            return;
        }
        SoulEntry entry = CompanionBrain.activeEntry(mob);
        if (entry == null) return;
        entry.activeEntity = null; entry.dimension = "";
        entry.readyAt = mob.level().getServer().overworld().getGameTime() + 20 * 60;
        SoulLedger.get(mob.level().getServer()).setDirty();
        SoulMinions.dismiss(mob.level().getServer(), mob.getUUID());
    }
    public static boolean preventDamage(LivingEntity entity, DamageSource source) {
        if (entity.level().isClientSide()) return false;
        Entity attacker = source.getEntity();
        if (attacker instanceof Mob mob) SoulMinions.tryInherit(mob);
        if (entity instanceof Mob mob) SoulMinions.tryInherit(mob);
        if ((CompanionBrain.isSoul(entity) || entity.getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.isPhasing()) && source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            return true;
        }
        if (attacker instanceof Mob mob && CompanionBrain.isSoul(mob) && CompanionBrain.allied(mob, entity))
            return true;
        if (attacker != null && entity instanceof Mob mob && CompanionBrain.isSoul(mob)
                && CompanionBrain.allied(mob, attacker)) return true;
            return false;
    }
    public static LivingEntity target(Mob mob, LivingEntity target) {
        if (mob.level().isClientSide()) return target;
        if (target != null) {
            SoulMinions.tryInherit(mob);
            if (target instanceof Mob targetMob) SoulMinions.tryInherit(targetMob);
        }
        if (!CompanionBrain.isSoul(mob)) return target;
        if (target != null && !CompanionBrain.canAttack(mob, target)) {
            target = null;
        }
        if (mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
            var memory = net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET;
            if (target == null) piglin.getBrain().eraseMemory(memory);
            else piglin.getBrain().setMemory(memory, target);
        }
        return target;
    }
}
