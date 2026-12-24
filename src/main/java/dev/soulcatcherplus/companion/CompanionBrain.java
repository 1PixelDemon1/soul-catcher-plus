// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.companion;

import dev.soulcatcherplus.api.SoulAdapters;
import dev.soulcatcherplus.api.SoulAdapter;
import dev.soulcatcherplus.data.*;
import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FlyingEntity;
import net.minecraft.entity.LivingEntity;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.controller.FlyingMovementController;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.monster.BlazeEntity;
import net.minecraft.entity.monster.VexEntity;
import net.minecraft.entity.passive.BatEntity;
import net.minecraft.entity.passive.IFlyingAnimal;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.pathfinding.FlyingPathNavigator;

public final class CompanionBrain {
    public static final String OWNER = "scp_owner", ENTRY = "scp_entry", MODE = "scp_mode";
    private static final int AGGRESSIVE_RANGE = 16;
    static final int FOLLOW_DISTANCE = 4;
    private static final int STUCK_TICKS = 100, TELEPORT_RETRY_TICKS = 20;
    // Server-thread-only transient state; values hold positions, never a strong reference to the mob.
    private static final Map<MobEntity, ReturnProgress> RETURNS = new WeakHashMap<>();
    public enum Mode {
        FOLLOW, WAIT, GUARD, AGGRESSIVE;

        public static Mode fromName(String name) {
            try { return valueOf(name); }
            catch (IllegalArgumentException e) { return FOLLOW; }
        }
    }
    public static boolean isSoul(Entity entity) { return entity.getPersistentData().hasUUID(OWNER); }
    public static UUID owner(Entity entity) { return entity.getPersistentData().getUUID(OWNER); }
    /** Roots own the active UUID; minions validate their separately persisted root UUID. */
    public static SoulEntry activeEntry(MobEntity mob) {
        if (!isSoul(mob) || mob.getServer() == null || !mob.getPersistentData().hasUUID(ENTRY)) return null;
        if (dev.soulcatcherplus.pylon.PylonSouls.isPylon(mob)) return dev.soulcatcherplus.pylon.PylonSouls.activeEntry(mob);
        SoulEntry entry = SoulLedger.get(mob.getServer()).player(owner(mob)).entries.get(mob.getPersistentData().getUUID(ENTRY));
        UUID root = SoulMinions.isMinion(mob) ? mob.getPersistentData().getUUID(SoulMinions.ROOT) : mob.getUUID();
        return entry != null && root.equals(entry.activeEntity) ? entry : null;
    }
    public static Mode mode(MobEntity mob) {
        return Mode.fromName(mob.getPersistentData().getString(MODE));
    }
    /** Ordinary ground mobs keep vanilla gravity when told to wait. */
    public static boolean holdsFlightPosition(MobEntity mob) {
        if (!mob.isAlive() || !(mob instanceof FlyingEntity || mob instanceof IFlyingAnimal || mob.isNoGravity()
                || mob.getMoveControl() instanceof FlyingMovementController || mob.getNavigation() instanceof FlyingPathNavigator
                || mob instanceof BatEntity || mob instanceof BlazeEntity || mob instanceof VexEntity
                || mob instanceof WitherEntity || mob instanceof EnderDragonEntity)) return false;
        return isSoul(mob) && Mode.WAIT.name().equals(mob.getPersistentData().getString(MODE));
    }
    public static boolean allied(MobEntity mob, Entity other) {
        UUID owner = owner(mob);
        if (other.getUUID().equals(owner)) return true;
        if (isSoul(other) && owner(other).equals(owner)) return true;
        if (owner.equals(SoulMinions.ownerUuid(other))) return true;
        ServerPlayerEntity player = mob.getServer() == null ? null : mob.getServer().getPlayerList().getPlayer(owner);
        return player != null && player.isAlliedTo(other);
    }
    public static boolean canAttack(MobEntity mob, LivingEntity target) {
        return target != mob && target.isAlive() && !allied(mob, target)
            && !(target instanceof PlayerEntity p && (p.isCreative() || p.isSpectator()))
            && mob.canAttack(target);
    }
    public static boolean isFriendlyTarget(LivingEntity attacker, LivingEntity target) {
        return target != null && attacker instanceof MobEntity mob && !mob.level.isClientSide
            && isSoul(mob) && allied(mob, target);
    }

    /** A multipart hit belongs to the entity that owns the hitbox. */
    public static Entity resolveTarget(Entity target) {
        return target instanceof net.minecraftforge.entity.PartEntity<?> part ? part.getParent() : target;
    }

    /** Check before hurt(): multipart targets and custom mobs can replace the damage source. */
    public static boolean isProtectedSoul(Entity attacker, Entity target) {
        if (attacker == null || attacker.level.isClientSide) return false;
        target = resolveTarget(target);
        return target instanceof MobEntity soul && isSoul(soul) && allied(soul, attacker);
    }
    public static void installStandardGoals(MobEntity mob) {
        resetReturn(mob);
        GoalSelector targets = mob.targetSelector;
        GoalSelector goals = mob.goalSelector;
        if (targets == null || goals == null) throw new IllegalStateException("Missing mob goal selectors");
        LegacyGoals.clear(targets);
        LegacyGoals.all(goals)
            .filter(goal -> goal instanceof HoldPositionGoal || goal instanceof FollowOwnerGoal
                || goal instanceof dev.soulcatcherplus.pylon.PylonPatrolGoal
                || dev.soulcatcherplus.pylon.PylonSouls.isPylon(mob)
                    && goal instanceof net.minecraft.entity.ai.goal.RandomWalkingGoal)
            .collect(com.google.common.collect.ImmutableList.toImmutableList()).forEach(goals::removeGoal);
        goals.addGoal(0, new HoldPositionGoal(mob));
        goals.addGoal(0, new FollowOwnerGoal(mob, true));
        if (dev.soulcatcherplus.pylon.PylonSouls.isPylon(mob))
            goals.addGoal(2, new dev.soulcatcherplus.pylon.PylonPatrolGoal(mob));
        else goals.addGoal(2, new FollowOwnerGoal(mob, false));
    }
    public static void tick(MobEntity mob) {
        if (mob.level.isClientSide || SoulMinions.isMinion(mob) || mob.tickCount % 5 != 0) return;
        SoulEntry entry = activeEntry(mob);
        if (entry == null) { resetReturn(mob); mob.remove(); return; }
        if (dev.soulcatcherplus.pylon.PylonSouls.isPylon(mob)) {
            resetReturn(mob);
            dev.soulcatcherplus.pylon.PylonSouls.tick(mob);
            return;
        }
        SoulBossBars.suppress(mob);
        ServerPlayerEntity player = mob.getServer().getPlayerList().getPlayer(owner(mob));
        // An absent owner may simply be logging in after saved entities load.
        if (player == null) { resetReturn(mob); return; }
        if (player.level != mob.level) {
            resetReturn(mob); SoulService.recall(mob.getServer(), entry); return;
        }
        if (mob.tickCount % 20 == 0) SoulNames.update(mob, player);
        if (!SoulAdapters.get(mob).usesStandardBrain(mob)) {
            resetReturn(mob);
            mob.setTarget(null);
            SoulAdapters.get(mob).tick(mob, player);
            mob.setPersistenceRequired();
            return;
        }
        if (mob.getTarget() != null && !canAttack(mob, mob.getTarget())) mob.setTarget(null);
        Mode mode = mode(mob);
        double followRange = followsOwner(mode) ? followRange(mob) : 0;
        double aggressionDistance = entry.aggressionDistance() == SoulEntry.AUTO_DISTANCE
            ? defaultAggressionDistance(followRange) : entry.aggressionDistance();
        boolean returning = updateReturn(mob, player, mode, entry, followRange, aggressionDistance);
        if (!returning) updateCombat(mob, player, mode, aggressionDistance * aggressionDistance);
        SoulAdapters.get(mob).tick(mob, player);
        if (returning) mob.setTarget(null);
        mob.setPersistenceRequired();
    }
    static boolean followsOwner(Mode mode) { return mode == Mode.FOLLOW || mode == Mode.AGGRESSIVE; }
    /** Custom flight must reach the owner's inner follow radius before resuming its idle orbit. */
    public static boolean isReturning(MobEntity mob) { return RETURNS.containsKey(mob); }
    static void resetReturn(MobEntity mob) { RETURNS.remove(mob); }

    private static double followRange(MobEntity mob) {
        double range = SoulAdapters.get(mob).followRange(mob);
        return Double.isFinite(range) && range >= FOLLOW_DISTANCE ? range : SoulAdapter.DEFAULT_FOLLOW_RANGE;
    }

    public static double defaultAggressionDistance(MobEntity mob) {
        return mob == null ? SoulEntry.DEFAULT_AGGRESSION_DISTANCE : defaultAggressionDistance(followRange(mob));
    }
    private static double defaultAggressionDistance(double range) {
        return Math.max(SoulEntry.DEFAULT_AGGRESSION_DISTANCE, range);
    }

    /** This watchdog runs even if a native goal prevents our return goal from starting. */
    private static boolean updateReturn(MobEntity mob, ServerPlayerEntity player, Mode mode, SoulEntry entry,
            double followRange, double aggressionDistance) {
        double distance = mob.distanceToSqr(player);
        if (!followsOwner(mode) || distance <= FOLLOW_DISTANCE * FOLLOW_DISTANCE) {
            resetReturn(mob);
            return false;
        }
        ReturnProgress progress = RETURNS.get(mob);
        long now = mob.level.getGameTime();
        boolean fighting = mob.getTarget() != null;
        int idleDistance = entry.followTeleportDistance() == SoulEntry.AUTO_DISTANCE
            ? SoulEntry.DEFAULT_FOLLOW_TELEPORT : entry.followTeleportDistance();
        double teleportRange = fighting ? aggressionDistance : idleDistance;
        if (fighting && distance <= teleportRange * teleportRange) {
            resetReturn(mob);
            return false;
        }
        double returnRange = fighting ? teleportRange : Math.min(followRange, teleportRange);
        if (progress == null) {
            if (distance <= returnRange * returnRange) return false;
            progress = new ReturnProgress(mob.position(), now);
            RETURNS.put(mob, progress);
            mob.getNavigation().stop(); // Abandon the old attack path only when return begins.
        }
        mob.setTarget(null);
        boolean stalled = progress.stalled(mob.position(), player.position(), now);
        if ((distance > teleportRange * teleportRange || stalled) && now >= progress.nextTeleportAt) {
            progress.nextTeleportAt = now + TELEPORT_RETRY_TICKS;
            teleportToOwner(mob, player);
        }
        return true;
    }
    private static final class ReturnProgress {
        private Vector3d progressAnchor;
        private long lastProgressAt, nextTeleportAt;

        ReturnProgress(Vector3d position, long now) { progressAnchor = position; lastProgressAt = now; }

        boolean stalled(Vector3d position, Vector3d owner, long now) {
            // Keep the last credited point: shuttling over the same ground must not reset the timer.
            // Compare against the same current owner position so owner movement alone cannot count as progress.
            if (progressAnchor.distanceTo(owner) - position.distanceTo(owner) >= 1) {
                progressAnchor = position;
                lastProgressAt = now;
            }
            return now - lastProgressAt >= STUCK_TICKS;
        }
    }
    private static void updateCombat(MobEntity mob, ServerPlayerEntity player, Mode mode, double aggressionDistanceSq) {
        if (mode == Mode.WAIT) mob.setTarget(null);
        else if (mode == Mode.GUARD) {
            guard(mob);
        } else if (mode == Mode.AGGRESSIVE) {
            if (mob.getTarget() == null) findHostile(mob, player, aggressionDistanceSq);
        } else if (mob.getTarget() == null) {
            LivingEntity attacker = player.getLastHurtByMob();
            LivingEntity victim = player.getLastHurtMob();
            if (attacker != null && player.tickCount - player.getLastHurtByMobTimestamp() < 200
                    && mob.distanceToSqr(attacker) < 32 * 32 && insideCombatArea(attacker, player, aggressionDistanceSq)
                    && canAttack(mob, attacker)) mob.setTarget(attacker);
            else if (victim != null && player.tickCount - player.getLastHurtMobTimestamp() < 200
                    && mob.distanceToSqr(victim) < 32 * 32 && insideCombatArea(victim, player, aggressionDistanceSq)
                    && canAttack(mob, victim)) mob.setTarget(victim);
        }
    }
    /** Shared stationary territory defense for player orders and block-bound guardians. */
    public static void guard(MobEntity mob) {
        BlockPos guard = BlockPos.of(mob.getPersistentData().getLong("scp_guard"));
        if (mob.getTarget() != null && (!canAttack(mob, mob.getTarget())
                || mob.getTarget().distanceToSqr(Vector3d.atCenterOf(guard)) > 16 * 16)) mob.setTarget(null);
        if (mob.getTarget() == null) findEnemy(mob, guard);
    }
    private static boolean insideCombatArea(LivingEntity target, ServerPlayerEntity player, double aggressionDistanceSq) {
        return target.distanceToSqr(player) <= aggressionDistanceSq;
    }
    /** Try loaded positions near the owner without recreating the mob or changing its orders. */
    public static boolean teleportToOwner(MobEntity mob, ServerPlayerEntity player) {
        if (mob.level.isClientSide || mob.level != player.level
                || mob instanceof SoulWyrmEntity && mob.isVehicle()) return false;
        Vector3d destination = SoulPlacement.findNear(mob, player, player.position());
        if (destination == null) return false;
        mob.stopRiding();
        if (mob.isPassenger()) return false; // A mod may veto dismounting through Forge.
        mob.teleportTo(destination.x, destination.y, destination.z);
        mob.setDeltaMovement(Vector3d.ZERO);
        mob.fallDistance = 0;
        resetReturn(mob);
        return true;
    }

    private static void findEnemy(MobEntity mob, BlockPos guard) {
        mob.level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(12),
            e -> e instanceof IMob && canAttack(mob, e)
                && e.distanceToSqr(net.minecraft.util.math.vector.Vector3d.atCenterOf(guard)) < 16 * 16)
            .stream().min(java.util.Comparator.comparingDouble(mob::distanceToSqr)).ifPresent(mob::setTarget);
    }
    private static void findHostile(MobEntity mob, ServerPlayerEntity owner, double aggressionDistanceSq) {
        mob.level.getEntitiesOfClass(MobEntity.class, mob.getBoundingBox().inflate(AGGRESSIVE_RANGE),
            target -> canAttack(mob, target) && mob.distanceToSqr(target) <= AGGRESSIVE_RANGE * AGGRESSIVE_RANGE
                && insideCombatArea(target, owner, aggressionDistanceSq)
                && mob.getSensing().canSee(target) && SoulAdapters.get(target).isHostile(target, owner))
            .stream().min(java.util.Comparator.comparingDouble(mob::distanceToSqr)).ifPresent(mob::setTarget);
    }
    private static final class HoldPositionGoal extends Goal {
        private final MobEntity mob;
        HoldPositionGoal(MobEntity mob) { this.mob = mob; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        public boolean canUse() { return mode(mob) == Mode.WAIT; }
        public void start() { mob.getNavigation().stop(); mob.setTarget(null); }
        public void tick() { mob.getNavigation().stop(); }
    }
    private static final class FollowOwnerGoal extends Goal {
        private final MobEntity mob;
        private ServerPlayerEntity player;
        private int ticksUntilRepath;
        private final boolean returningOnly;
        FollowOwnerGoal(MobEntity mob, boolean returningOnly) {
            this.mob = mob; this.returningOnly = returningOnly;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }
        public boolean canUse() {
            if (dev.soulcatcherplus.pylon.PylonSouls.isPylon(mob))
                return false;
            player = mob.getServer().getPlayerList().getPlayer(owner(mob));
            if (returningOnly) return player != null && followsOwner(mode(mob)) && RETURNS.containsKey(mob);
            if (RETURNS.containsKey(mob)) return false;
            return player != null && mob.getTarget() == null && mode(mob) != Mode.WAIT
                && (mode(mob) == Mode.GUARD || mob.distanceToSqr(player) > FOLLOW_DISTANCE * FOLLOW_DISTANCE);
        }
        public boolean canContinueToUse() { return canUse(); }
        public void start() { ticksUntilRepath = 0; }
        public void stop() { mob.getNavigation().stop(); }
        public void tick() {
            if (returningOnly) mob.setTarget(null);
            BlockPos destination = mode(mob) == Mode.GUARD
                ? BlockPos.of(mob.getPersistentData().getLong("scp_guard")) : player.blockPosition();
            // Goals can tick only on odd mob ticks, so a global % 10 check can miss every update.
            if (--ticksUntilRepath <= 0) {
                ticksUntilRepath = 10;
                mob.getNavigation().moveTo(destination.getX() + 0.5,
                    destination.getY(), destination.getZ() + 0.5, 1.1);
            }
        }
    }
    private CompanionBrain() {}
}
