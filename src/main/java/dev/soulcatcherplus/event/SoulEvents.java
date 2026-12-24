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
import dev.soulcatcherplus.item.SoulMedium;
import dev.soulcatcherplus.item.SoulSeal;
import dev.soulcatcherplus.pylon.PylonSouls;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID)
public final class SoulEvents {
    @SubscribeEvent public static void trackScrollToss(net.minecraftforge.event.entity.item.ItemTossEvent event) {
        var item = event.getEntity();
        if (!item.level().isClientSide && item.getItem().getItem() == SoulCatcherPlus.INACTIVE_SOUL_SCROLL.get())
            item.setThrower(event.getPlayer().getUUID());
    }

    @SubscribeEvent public static void mediumTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent event) {
        if (dev.soulcatcherplus.item.SoulMedium.isApplied(event.getItemStack())) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_medium",
                dev.soulcatcherplus.item.SoulMedium.BASE_SLOTS).withStyle(net.minecraft.ChatFormatting.AQUA));
        }
    }
    // Sneaking normally bypasses block use when either hand holds an item.
    @SubscribeEvent public static void interactFlask(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().isSecondaryUseActive() && event.getUseBlock() == Event.Result.DEFAULT
                && event.getItemStack().getItem() instanceof dev.soulcatcherplus.item.SoulCage
                && event.getLevel().getBlockState(event.getPos()).is(dev.soulcatcherplus.flask.SoulFlasks.BLOCK.get())) {
            event.setUseBlock(Event.Result.ALLOW);
        }
    }

    @SubscribeEvent public static void interactPylon(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().isSecondaryUseActive()) return;
        var block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (block instanceof dev.soulcatcherplus.pylon.SoulPylonBlock
                || block instanceof dev.soulcatcherplus.projector.SoulProjectorBlock
                || block instanceof dev.soulcatcherplus.altar.SoulAltarBlock) {
            event.setUseBlock(Event.Result.ALLOW);
            event.setUseItem(Event.Result.DENY);
        }
    }
    /** Handle creative use before vanilla restores the old stack count after Item.use. */
    @SubscribeEvent public static void creativeScrollUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getEntity().isCreative() || !(event.getItemStack().getItem() instanceof SoulScroll scroll)) return;
        event.setCancellationResult(scroll.use(event.getLevel(), event.getEntity(), event.getHand()).getResult());
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interactAt(PlayerInteractEvent.EntityInteractSpecific event) {
        // Some mobs consume the hit-position interaction before the general interaction fires.
        interactWithSoulItem(event, event.getTarget());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        interactWithSoulItem(event, event.getTarget());
    }

    private static void interactWithSoulItem(PlayerInteractEvent event, Entity target) {
        var stack = event.getItemStack();
        var item = stack.getItem();
        if (!(item instanceof SoulSeal) && !SoulMedium.worksWith(stack)) return;
        if (!(CompanionBrain.resolveTarget(target) instanceof LivingEntity living)) return;
        var player = event.getEntity();
        if (player.isSpectator()) return;
        var result = item instanceof SoulSeal
            ? item.interactLivingEntity(stack, player, living, event.getHand())
            : SoulMedium.interact(stack, player, living);
        if (result != net.minecraft.world.InteractionResult.PASS) {
            event.setCancellationResult(result); event.setCanceled(true);
        }
    }
    @SubscribeEvent public static void reload(AddReloadListenerEvent event) { event.addListener(new SoulProfiles()); }
    private static ServerPlayer creditedPlayer(Entity source) {
        if (source instanceof ServerPlayer player) return player;
        if (source != null && CompanionBrain.isSoul(source))
            return source.getServer().getPlayerList().getPlayer(CompanionBrain.owner(source));
        return null;
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel world)) return;
        SoulMinions.tryInherit(mob);
        if (CompanionBrain.isSoul(mob)) {
            SoulNetwork.dissolve(mob);
            if (!SoulMinions.isMinion(mob)) endCompanion(mob);
            return;
        }
        creditVictory(event, mob);
        releaseMarkedSoul(mob, world);
    }

    private static void creditVictory(LivingDeathEvent event, Mob mob) {
        Entity killer = event.getSource().getEntity();
        if (event.getSource().getDirectEntity() instanceof dev.soulcatcherplus.entity.SoulBoltEntity bolt
                && bolt.getOwner() instanceof ServerPlayer shooter) {
            killer = shooter;
        }
        if (killer instanceof Mob attacker) SoulMinions.tryInherit(attacker);
        Mob pylonAttacker = killer instanceof Mob attacker && PylonSouls.isPylon(attacker) ? attacker : null;
        if (pylonAttacker != null) {
            PylonSouls.creditVictory(pylonAttacker, mob);
            return;
        }
        ServerPlayer player = creditedPlayer(killer);
        if (player != null) SoulCages.credit(player, SoulEnchantments.victoryEnergy(player, SoulProfiles.get(mob).energy()));
    }

    private static void releaseMarkedSoul(Mob mob, ServerLevel world) {
        CompoundTag tag = mob.getPersistentData();
        if (!tag.hasUUID("scp_mark_owner") || tag.getLong("scp_mark_until") < world.getServer().overworld().getGameTime()
                || !SoulProfiles.get(mob).enabled()) return;
        ServerPlayer owner = world.getServer().getPlayerList().getPlayer(tag.getUUID("scp_mark_owner"));
        if (owner == null) return;
        SoulAdapter adapter = SoulAdapters.get(mob);
        if (!adapter.canCapture(mob, owner) || MinecraftForge.EVENT_BUS.post(new SoulEvent.Capture(owner, mob))) return;
        try {
            SoulEntry soul = new SoulEntry(UUID.randomUUID(), mob.getType().builtInRegistryHolder().key().location().toString(),
                mob.getName().getString(), SoulSnapshots.sanitize(adapter.capture(mob)), mob.getMaxHealth());
            SoulRemnant remnant = SoulCatcherPlus.REMNANT.get().create(world);
            if (remnant == null) return;
            remnant.initialize(owner, soul);
            // A remnant below the void threshold would disappear on its first tick.
            remnant.moveTo(mob.getX(), Math.max(world.getMinBuildHeight(), mob.getY()) + 0.5, mob.getZ());
            if (!world.addFreshEntity(remnant)) SoulService.message(owner, "unsupported");
        } catch (RuntimeException error) {
            org.apache.logging.log4j.LogManager.getLogger().error("Failed soul capture: {}", mob.getType(), error);
            SoulService.message(owner, "unsupported");
        }
    }
    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SoulService.tickTeleport(player);
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        if (mob.tickCount % 5 == 0) SoulMinions.tryInherit(mob);
        if (SoulMinions.isMinion(mob)) {
            if (!SoulMinions.tick(mob)) event.setCanceled(true);
        } else if (CompanionBrain.isSoul(mob)) CompanionBrain.tick(mob);
        else if (mob.tickCount % 10 == 0 && mob.getPersistentData().hasUUID("scp_mark_owner")
                && mob.getPersistentData().getLong("scp_mark_until") >= mob.getServer().overworld().getGameTime())
            ((net.minecraft.server.level.ServerLevel) mob.level()).sendParticles(ParticleTypes.SOUL,
                mob.getX(), mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(), 1, 0.1, 0.05, 0.1, 0);
    }
    @SubscribeEvent public static void constructing(EntityEvent.EntityConstructing event) {
        SoulSpawnContext.constructed(event.getEntity());
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || event.getLevel().isClientSide) return;
        SoulMinions.inheritOnJoin(mob, event.loadedFromDisk());
        if (!CompanionBrain.isSoul(mob)) return;
        if (CompanionBrain.activeEntry(mob) == null) {
            // Register a stale loaded raven's native passengers before the brain discards it.
            // Its normal remove path then releases the real cargo instead of losing saved loot.
            if (!(mob instanceof dev.soulcatcherplus.entity.SoulRavenEntity) || mob.getPassengers().isEmpty())
                event.setCanceled(true);
            return;
        }
        if (SoulMinions.isMinion(mob)) SoulMinions.configure(mob);
        else if (event.loadedFromDisk()) SoulAdapters.get(mob).configureCompanion(mob);
        SoulNames.update(mob);
        SoulBossBars.suppress(mob);
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || event.getLevel().isClientSide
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
        entry.readyAt = mob.getServer().overworld().getGameTime() + 20 * 60;
        SoulLedger.get(mob.getServer()).setDirty();
        SoulMinions.dismiss(mob.getServer(), mob.getUUID());
    }
    @SubscribeEvent public static void pylonTravel(net.minecraftforge.event.entity.EntityTravelToDimensionEvent event) {
        if (dev.soulcatcherplus.pylon.PylonSouls.isPylon(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Mob mob && !mob.level().isClientSide) SoulMinions.tryInherit(mob);
        if (event.getEntity() instanceof ServerPlayer player && CompanionBrain.isSoul(event.getTarget()))
            SoulNetwork.ghost(player, event.getTarget());
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SoulService.recallAll(player);
    }
    @SubscribeEvent public static void playerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) SoulService.recallAll(player);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void directAttack(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        if (CompanionBrain.isProtectedSoul(event.getEntity(), event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent public static void dismountWyrm(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity().getVehicle() instanceof SoulWyrmEntity) event.getEntity().stopRiding();
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void damage(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof Mob mob) SoulMinions.tryInherit(mob);
        if (event.getEntity() instanceof Mob mob) SoulMinions.tryInherit(mob);
        if ((CompanionBrain.isSoul(event.getEntity()) || event.getEntity().getVehicle() instanceof SoulWyrmEntity wyrm && wyrm.isPhasing()) && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) {
            event.setCanceled(true);
            return;
        }
        if (attacker instanceof Mob mob && CompanionBrain.isSoul(mob) && CompanionBrain.allied(mob, event.getEntity()))
            event.setCanceled(true);
        if (attacker != null && event.getEntity() instanceof Mob mob && CompanionBrain.isSoul(mob)
                && CompanionBrain.allied(mob, attacker)) event.setCanceled(true);
    }
    @SubscribeEvent public static void drops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide) SoulMinions.tryInherit(mob);
        if (CompanionBrain.isSoul(event.getEntity())) { event.getDrops().clear(); event.setCanceled(true); }
    }
    @SubscribeEvent public static void xp(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide) SoulMinions.tryInherit(mob);
        if (CompanionBrain.isSoul(event.getEntity())) { event.setDroppedExperience(0); event.setCanceled(true); }
    }
    @SubscribeEvent public static void conversion(LivingConversionEvent.Pre event) {
        if (CompanionBrain.isSoul(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void target(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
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
