// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.event;

import dev.soulcatcherplus.entity.SoulWyrmEntity;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.api.*;
import dev.soulcatcherplus.companion.*;
import dev.soulcatcherplus.data.*;
import dev.soulcatcherplus.entity.SoulRemnant;
import dev.soulcatcherplus.enchantment.SoulEnchantments;
import dev.soulcatcherplus.network.SoulNetwork;
import dev.soulcatcherplus.item.SoulScroll;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID)
public final class SoulEvents {
    @SubscribeEvent public static void mediumTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent event) {
        if (dev.soulcatcherplus.item.SoulMedium.isApplied(event.getItemStack())) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_medium",
                dev.soulcatcherplus.item.SoulMedium.BASE_SLOTS).withStyle(net.minecraft.ChatFormatting.AQUA));
        }
    }
    /** Handle creative use before vanilla restores the old stack count after Item.use. */
    @SubscribeEvent public static boolean creativeScrollUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getEntity().isCreative() || !(event.getItemStack().getItem() instanceof SoulScroll scroll)) return false;
        event.setCancellationResult(scroll.use(event.getLevel(), event.getEntity(), event.getHand()));
        return true;
    }

    @SubscribeEvent public static boolean trackScrollToss(net.minecraftforge.event.entity.item.ItemTossEvent event) {
        if (event.getEntity().getItem().is(SoulCatcherPlus.INACTIVE_SOUL_SCROLL.get()))
            event.getEntity().setThrower(event.getPlayer());
        return false;
    }

    @SubscribeEvent public static boolean interactFlask(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().isSecondaryUseActive() && event.getUseBlock() == net.minecraftforge.common.util.Result.DEFAULT
                && event.getItemStack().getItem() instanceof dev.soulcatcherplus.item.SoulCage
                && event.getLevel().getBlockState(event.getPos()).is(dev.soulcatcherplus.flask.SoulFlasks.BLOCK.get()))
            event.setUseBlock(net.minecraftforge.common.util.Result.ALLOW);
        return false;
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean interact(PlayerInteractEvent.EntityInteractSpecific event) {
        var stack = event.getItemStack();
        var player = event.getEntity();
        if (player.isSpectator() || !(CompanionBrain.resolveTarget(event.getTarget()) instanceof LivingEntity living)) return false;
        net.minecraft.world.InteractionResult result;
        if (stack.getItem() instanceof dev.soulcatcherplus.item.SoulSeal)
            result = stack.getItem().interactLivingEntity(stack, player, living, event.getHand());
        else if (dev.soulcatcherplus.item.SoulMedium.worksWith(stack))
            result = dev.soulcatcherplus.item.SoulMedium.interact(stack, player, living);
        else return false;
        if (result == net.minecraft.world.InteractionResult.PASS) return false;
        event.setCancellationResult(result);
        return true;
    }
    @SubscribeEvent public static void reload(AddReloadListenerEvent event) { event.addListener(new SoulProfiles()); }
    private static ServerPlayer creditedPlayer(Entity source) {
        if (source instanceof ServerPlayer player) return player;
        if (source != null && CompanionBrain.isSoul(source))
            return source.level().getServer().getPlayerList().getPlayer(CompanionBrain.owner(source));
        return null;
    }
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        SoulMinions.tryInherit(mob);
        if (CompanionBrain.isSoul(mob)) {
            SoulNetwork.dissolve(mob);
            if (!SoulMinions.isMinion(mob)) endCompanion(mob);
            return;
        }
        Entity killer = event.getSource().getEntity();
        if (event.getSource().getDirectEntity() instanceof dev.soulcatcherplus.entity.SoulBoltEntity bolt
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
        CompoundTag tag = mob.getPersistentData();
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel world)
                || !dev.soulcatcherplus.data.SoulNbt.hasUuid(tag, "scp_mark_owner")
                || tag.getLongOr("scp_mark_until", 0L) < world.getServer().overworld().getGameTime()
                || !SoulProfiles.get(mob).enabled()) return;
        ServerPlayer player = world.getServer().getPlayerList().getPlayer(dev.soulcatcherplus.data.SoulNbt.uuid(tag, "scp_mark_owner"));
        if (player == null) return;
        SoulAdapter adapter = SoulAdapters.get(mob);
        if (!adapter.canCapture(mob, player) || SoulEvent.Capture.BUS.post(new SoulEvent.Capture(player, mob))) return;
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
    @SubscribeEvent public static boolean tick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SoulService.tickTeleport(player);
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return false;
        if (mob.tickCount % 5 == 0) SoulMinions.tryInherit(mob);
        if (SoulMinions.isMinion(mob)) {
            if (!SoulMinions.tick(mob)) return true;
        } else if (CompanionBrain.isSoul(mob)) CompanionBrain.tick(mob);
        else if (mob.tickCount % 10 == 0 && dev.soulcatcherplus.data.SoulNbt.hasUuid(mob.getPersistentData(), "scp_mark_owner")
                && mob.getPersistentData().getLongOr("scp_mark_until", 0L) >= mob.level().getServer().overworld().getGameTime())
            ((net.minecraft.server.level.ServerLevel) mob.level()).sendParticles(ParticleTypes.SOUL,
                mob.getX(), mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(), 1, 0.1, 0.05, 0.1, 0);
            return false;
    }
    @SubscribeEvent public static void constructing(EntityEvent.EntityConstructing event) {
        SoulSpawnContext.constructed(event.getEntity());
    }
    @SubscribeEvent public static boolean join(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || event.getLevel().isClientSide()) return false;
        SoulMinions.inheritOnJoin(mob, event.loadedFromDisk());
        if (!CompanionBrain.isSoul(mob)) return false;
        if (CompanionBrain.activeEntry(mob) == null) {
            // Register a stale loaded raven's native passengers before the brain discards it.
            // Its normal remove path then releases the real cargo instead of losing saved loot.
            if (!(mob instanceof dev.soulcatcherplus.entity.SoulRavenEntity) || mob.getPassengers().isEmpty())
                return true;
            return false;
        }
        if (SoulMinions.isMinion(mob)) SoulMinions.configure(mob);
        else if (event.loadedFromDisk()) SoulAdapters.get(mob).configureCompanion(mob);
        SoulNames.update(mob);
        SoulBossBars.suppress(mob);
            return false;
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || event.getLevel().isClientSide()
                || !CompanionBrain.isSoul(mob) || SoulMinions.isMinion(mob)) return;
        if (SoulSpawnContext.wasDestroyed(mob)) endCompanion(mob);
    }
    @SubscribeEvent public static boolean pylonTravel(net.minecraftforge.event.entity.EntityTravelToDimensionEvent event) {
        return dev.soulcatcherplus.pylon.PylonSouls.isPylon(event.getEntity());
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
    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Mob mob && !mob.level().isClientSide()) SoulMinions.tryInherit(mob);
        if (event.getEntity() instanceof ServerPlayer player && CompanionBrain.isSoul(event.getTarget()))
            SoulNetwork.ghost(player, event.getTarget());
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SoulService.recallAll(player);
    }
    @SubscribeEvent public static void playerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SoulService.recallAll(player);
    }
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean directAttack(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        return CompanionBrain.isProtectedSoul(event.getEntity(), event.getTarget());
    }

    @SubscribeEvent public static void dismountWyrm(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity().getVehicle() instanceof SoulWyrmEntity) event.getEntity().stopRiding();
    }
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean damage(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide()) return false;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof Mob mob) SoulMinions.tryInherit(mob);
        if (event.getEntity() instanceof Mob mob) SoulMinions.tryInherit(mob);
        if ((CompanionBrain.isSoul(event.getEntity()) || event.getEntity().getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.isPhasing()) && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            return true;
        }
        if (attacker instanceof Mob mob && CompanionBrain.isSoul(mob) && CompanionBrain.allied(mob, event.getEntity()))
            return true;
        if (attacker != null && event.getEntity() instanceof Mob mob && CompanionBrain.isSoul(mob)
                && CompanionBrain.allied(mob, attacker)) return true;
            return false;
    }
    @SubscribeEvent public static boolean drops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) SoulMinions.tryInherit(mob);
        if (CompanionBrain.isSoul(event.getEntity())) { event.getDrops().clear(); return true; }
            return false;
    }
    @SubscribeEvent public static boolean xp(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) SoulMinions.tryInherit(mob);
        if (CompanionBrain.isSoul(event.getEntity())) { event.setDroppedExperience(0); return true; }
            return false;
    }
    @SubscribeEvent public static boolean conversion(LivingConversionEvent.Pre event) {
        if (CompanionBrain.isSoul(event.getEntity())) return true;
            return false;
    }
    @SubscribeEvent(priority = Priority.LOWEST) public static void target(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        LivingEntity target = event.getNewTarget();
        if (target != null) {
            SoulMinions.tryInherit(mob);
            if (target instanceof Mob targetMob) SoulMinions.tryInherit(targetMob);
        }
        if (!CompanionBrain.isSoul(mob)) return;
        if (target != null && !CompanionBrain.canAttack(mob, target)) {
            target = null;
            event.setNewTarget(null);
        }
        if (event.getTargetType() == LivingChangeTargetEvent.LivingTargetType.MOB_TARGET
                && mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
            var memory = net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET;
            if (target == null) piglin.getBrain().eraseMemory(memory);
            else piglin.getBrain().setMemory(memory, target);
        }
    }
}
