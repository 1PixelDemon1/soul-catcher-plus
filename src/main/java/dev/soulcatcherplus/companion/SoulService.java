// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.companion;

import dev.soulcatcherplus.api.*;
import dev.soulcatcherplus.data.*;
import dev.soulcatcherplus.network.SoulNetwork;
import dev.soulcatcherplus.item.SoulScythe;
import dev.soulcatcherplus.enchantment.SoulEnchantments;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class SoulService {
    public static PlayerSouls data(ServerPlayer player) { return SoulLedger.get(player.level().getServer()).player(player.getUUID()); }
    public static void changed(ServerPlayer player) { SoulLedger.get(player.level().getServer()).setDirty(); }
    public static void message(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.soulcatcherplus." + key, args), true);
    }
    public static boolean holdsScythe(ServerPlayer player) {
        return dev.soulcatcherplus.item.SoulMedium.baseSlots(player) > 0;
    }
    /** Shared equipment-only limit; querying it does not scan the player's soul collection. */
    public static int summonLimit(ServerPlayer player) {
        int baseSlots = dev.soulcatcherplus.item.SoulMedium.baseSlots(player);
        if (baseSlots == 0 || baseSlots == SummonRules.UNLIMITED_SLOTS) return baseSlots;
        return baseSlots + SoulEnchantments.additionalSlots(player);
    }
    public static SummonRules.Context summonContext(ServerPlayer player, SoulCages.Pool pool) {
        return SummonRules.context(data(player), summonLimit(player),
            pool.energy(), pool.capacity(), player.level().getServer().overworld().getGameTime());
    }
    public static void summon(ServerPlayer player, UUID id) {
        PlayerSouls collection = data(player);
        SoulEntry entry = collection.entries.get(id);
        if (entry == null) return;
        SummonRules.Context context = summonContext(player, SoulCages.pool(player));
        SummonRules.Availability availability = SummonRules.inspect(context, entry);
        if (availability.status() != SummonRules.Status.READY) {
            switch (availability.status()) {
                case ACTIVE -> { }
                case OTHER_FORM_ACTIVE -> message(player, "variant_active");
                case RECOVERING -> message(player, "cooldown", availability.recoverySeconds());
                case NO_SCYTHE -> message(player, "scythe_needed");
                case NO_CAGE -> message(player, "cage_needed");
                case CAGE_TOO_SMALL -> message(player, "cage_too_small", entry.cost);
                case LIMIT_REACHED -> message(player, "capacity", context.limit());
                case LOW_ENERGY -> message(player, "energy_needed", entry.cost);
                case READY -> { }
            }
            return;
        }
        EntityType<?> type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(entry.entityType)).orElse(null);
        if (type == null) { message(player, "missing_mod"); return; }
        Entity created = type.create(player.level(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
        if (!(created instanceof Mob mob)) { message(player, "unsupported"); return; }
        SoulCages.Payment payment = null;
        boolean completed = false;
        try {
            dev.soulcatcherplus.data.SoulNbt.restore(mob,SoulSnapshots.sanitize(entry.snapshot()));
            SoulSpawnContext.markFresh(mob);
            mob.setUUID(UUID.randomUUID());
            mob.setHealth(mob.getMaxHealth());
            for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) mob.setDropChance(slot,0); mob.deathTime = 0;
            mob.setPersistenceRequired(); mob.setCanPickUpLoot(false);
            dev.soulcatcherplus.data.SoulNbt.putUuid(dev.soulcatcherplus.SoulData.of(mob), CompanionBrain.OWNER, player.getUUID());
            dev.soulcatcherplus.data.SoulNbt.putUuid(dev.soulcatcherplus.SoulData.of(mob), CompanionBrain.ENTRY, entry.id);
            setOrder(player, mob, SoulAdapters.get(mob).usesStandardBrain(mob)
                ? collection.summonOrder : CompanionBrain.Mode.FOLLOW);
            SoulAdapters.get(mob).prepareSummon(mob, player);
            SoulAdapters.get(mob).configureCompanion(mob);
            SoulBossBars.suppress(mob);
            if (!place(mob, player)) { message(player, "no_space"); return; }
            if (SoulEvent.cancelled(new SoulEvent.Summon(player, mob))) return;
            SoulNames.update(mob, player);
            // Charge only after integrations approve, before join callbacks can use the companion.
            payment = SoulCages.trySpend(player, entry.cost);
            if (payment == null) {
                message(player, SoulCages.hasCage(player) ? "energy_needed" : "cage_needed", entry.cost);
                return;
            }
            // Canonical identity must be visible to EntityJoinLevelEvent.
            entry.activeEntity = mob.getUUID();
            entry.dimension = player.level().dimension().identifier().toString();
            if (!player.level().addFreshEntity(mob)) {
                entry.activeEntity = null; entry.dimension = "";
                SoulMinions.dismiss(player.level().getServer(), mob.getUUID());
                return;
            }
            changed(player);
            message(player, "summoned", entry.displayName());
            completed = true;
        } catch (RuntimeException error) {
            entry.activeEntity = null; entry.dimension = "";
            if ((created.level().getEntity(created.getId()) == created)) created.discard();
            SoulMinions.dismiss(player.level().getServer(), created.getUUID());
            org.apache.logging.log4j.LogManager.getLogger().error("Unable to summon {}", entry.entityType, error);
            message(player, "unsupported");
        } finally {
            if (!completed && payment != null) payment.refund();
        }
    }
    private static boolean place(Mob mob, ServerPlayer player) {
        Vec3 ahead = player.position().add(player.getLookAngle().multiply(3, 0, 3));
        Vec3 destination = SoulPlacement.findNear(mob, player, ahead);
        if (destination == null) return false;
        mob.snapTo(destination.x, destination.y, destination.z, player.getYRot(), 0);
        return true;
    }

    public static void recall(MinecraftServer server, SoulEntry entry) {
        recall(server, entry, null);
    }
    private static void recall(MinecraftServer server, SoulEntry entry, ServerPlayer ownerHint) {
        if (entry.activeEntity == null) return;
        SoulLedger ledger = SoulLedger.get(server);
        UUID active = entry.activeEntity;
        entry.activeEntity = null; entry.dimension = "";
        // Invalidate before adapter callbacks, so repeated/reentrant recalls cannot refund twice.
        ledger.setDirty();
        // Unloaded entities are invalidated now and discarded when their chunk loads.
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(active);
            if (!(entity instanceof Mob mob) || !CompanionBrain.isSoul(mob)
                    || !dev.soulcatcherplus.data.SoulNbt.hasUuid(dev.soulcatcherplus.SoulData.of(mob), CompanionBrain.ENTRY)
                    || !entry.id.equals(dev.soulcatcherplus.data.SoulNbt.uuid(dev.soulcatcherplus.SoulData.of(mob), CompanionBrain.ENTRY))) continue;
            UUID ownerId = CompanionBrain.owner(mob);
            PlayerSouls collection = ledger.player(ownerId);
            if (collection.entries.get(entry.id) != entry) continue;
            // Capture current HP before an integration's cleanup can change the mob.
            int refund = mob.isAlive() ? SoulBalance.recallEnergy(mob.getHealth()) : 0;
            ServerPlayer owner = ownerHint != null && ownerHint.getUUID().equals(ownerId)
                ? ownerHint : server.getPlayerList().getPlayer(ownerId);
            try {
                if (owner != null) SoulAdapters.get(mob).onRecall(mob, owner);
            } catch (RuntimeException error) {
                org.apache.logging.log4j.LogManager.getLogger().warn("Failed soul recall cleanup: {}", entry.entityType, error);
            }
            SoulNetwork.dissolve(mob);
            mob.discard();
            if (owner != null) SoulCages.credit(owner, refund);
            break;
        }
        SoulMinions.dismiss(server, active);
    }
    public static void recallAll(ServerPlayer player) {
        data(player).entries.values().forEach(e -> recall(player.level().getServer(), e, player));
        changed(player);
    }
    /** The supplied ID is resolved only in this player's collection, never in another player's data. */
    public static void forgetForm(ServerPlayer player, UUID id) {
        if (!holdsScythe(player)) { message(player, "forget_scythe_needed"); return; }
        PlayerSouls collection = data(player);
        SoulEntry target = collection.entries.get(id);
        if (target == null) return;
        // Keep the entry valid during native onRecall callbacks and the normal energy refund.
        recall(player.level().getServer(), target, player);
        collection.forget(id);
        changed(player);
        message(player, "forgotten");
    }
    public static void command(ServerPlayer player, CompanionBrain.Mode mode) {
        PlayerSouls collection = data(player);
        if (collection.commandGroup) collection.summonOrder = mode;
        collection.entries.values().stream().filter(e -> receivesCommand(collection, e))
            .forEach(e -> applyCommand(player, e, mode));
        changed(player);
    }
    /** Address the whole owned group without changing the collection's saved command scope. */
    public static void commandAll(ServerPlayer player, CompanionBrain.Mode mode) {
        data(player).entries.values().forEach(entry -> applyCommand(player, entry, mode));
        changed(player);
    }
    /** Address one owned entry without changing the collection's selected species or group scope. */
    public static void commandOne(ServerPlayer player, UUID id, CompanionBrain.Mode mode) {
        SoulEntry entry = data(player).entries.get(id);
        if (entry != null && applyCommand(player, entry, mode)) changed(player);
    }
    /** Collection orders follow the selected-species / whole-group scope. */
    public static void teleport(ServerPlayer player) {
        PlayerSouls collection = data(player);
        teleportEntries(player, entry -> receivesCommand(collection, entry));
    }
    /** Wheel orders never alter the saved collection selection or scope. */
    public static void teleportAll(ServerPlayer player) {
        teleportEntries(player, entry -> true);
    }
    public static void teleportOne(ServerPlayer player, UUID id) {
        teleportEntries(player, entry -> entry.id.equals(id));
    }
    private static final Map<ServerPlayer, PendingTeleport> TELEPORTS = new WeakHashMap<>();

    private static final class PendingTeleport {
        Vec3 origin;
        final Identifier dimension;
        HashSet<UUID> retry;
        int attempts;

        PendingTeleport(ServerPlayer player) {
            dimension = player.level().dimension().identifier();
        }
    }

    public static void beforeTeleport(ServerPlayer player) {
        PendingTeleport pending = TELEPORTS.computeIfAbsent(player, PendingTeleport::new);
        if (pending.origin == null) pending.origin = player.position();
    }

    /** Check the final position after possible rollbacks. Small corrections and dismounts stay within follow range. */
    public static void tickTeleport(ServerPlayer player) {
        PendingTeleport pending = TELEPORTS.remove(player);
        if (pending == null || !player.isAlive() || player.isSpectator() || player.isChangingDimension()
                || !pending.dimension.equals(player.level().dimension().identifier())) return;
        // Only a new, confirmed jump supersedes retries for the previous destination.
        if (pending.origin != null && pending.origin.distanceToSqr(player.position())
                > CompanionBrain.FOLLOW_DISTANCE * CompanionBrain.FOLLOW_DISTANCE) {
            pending.retry = null;
            pending.attempts = 0;
        } else if (pending.retry == null) return;
        pending.origin = null;
        HashSet<UUID> failed = new HashSet<>();
        for (SoulEntry entry : data(player).entries.values()) {
            if (entry.activeEntity == null || pending.retry != null && !pending.retry.contains(entry.activeEntity)) continue;
            Mob mob = activeMob(player, entry);
            if (mob == null || !CompanionBrain.followsOwner(CompanionBrain.mode(mob))) continue;
            if (!moveCompanion(player, mob)) failed.add(entry.activeEntity);
        }
        // A large companion's bounding box may need several destination chunks to finish loading.
        if (!failed.isEmpty() && ++pending.attempts < 20) {
            pending.retry = failed;
            TELEPORTS.put(player, pending);
        }
    }

    private static boolean moveCompanion(ServerPlayer player, Mob mob) {
        if (!CompanionBrain.teleportToOwner(mob, player)) return false;
        mob.setTarget(null);
        mob.getNavigation().stop();
        return true;
    }

    private static void teleportEntries(ServerPlayer player, java.util.function.Predicate<SoulEntry> selected) {
        if (!holdsScythe(player)) { message(player, "teleport_scythe_needed"); return; }
        int moved = 0, failed = 0;
        for (SoulEntry entry : data(player).entries.values()) {
            if (entry.activeEntity == null || !selected.test(entry)) continue;
            Mob mob = activeMob(player, entry);
            if (mob == null || !moveCompanion(player, mob)) { failed++; continue; }
            if (CompanionBrain.mode(mob) == CompanionBrain.Mode.GUARD)
                dev.soulcatcherplus.SoulData.of(mob).putLong("scp_guard", mob.blockPosition().asLong());
            moved++;
        }
        if (failed > 0) message(player, "teleport_partial", moved, failed);
        else if (moved > 0) message(player, "teleported", moved);
    }
    /** Resolve canonical ownership without loading a chunk for a menu request. */
    public static Mob activeMob(ServerPlayer player, SoulEntry entry) {
        Entity entity = entry.activeEntity == null ? null : player.level().getEntity(entry.activeEntity);
        if (!(entity instanceof Mob mob) || !mob.isAlive() || !CompanionBrain.isSoul(mob)
                || !player.getUUID().equals(CompanionBrain.owner(mob))
                || !dev.soulcatcherplus.data.SoulNbt.hasUuid(dev.soulcatcherplus.SoulData.of(mob), CompanionBrain.ENTRY)
                || !entry.id.equals(dev.soulcatcherplus.data.SoulNbt.uuid(dev.soulcatcherplus.SoulData.of(mob), CompanionBrain.ENTRY))) return null;
        return mob;
    }
    private static boolean applyCommand(ServerPlayer player, SoulEntry entry, CompanionBrain.Mode mode) {
        Mob mob = activeMob(player, entry);
        if (mob == null) return false;
        if (!SoulAdapters.get(mob).usesStandardBrain(mob)) return false;
        CompanionBrain.resetReturn(mob);
        mob.setTarget(null);
        setOrder(player, mob, mode);
        mob.getNavigation().stop();
        return true;
    }
    private static void setOrder(ServerPlayer player, Mob mob, CompanionBrain.Mode mode) {
        dev.soulcatcherplus.SoulData.of(mob).putString(CompanionBrain.MODE, mode.name());
        if (mode == CompanionBrain.Mode.GUARD)
            dev.soulcatcherplus.SoulData.of(mob).putLong("scp_guard", player.blockPosition().asLong());
    }
    public static void attack(ServerPlayer player, LivingEntity target) {
        PlayerSouls collection = data(player);
        collection.entries.values().stream().filter(e -> receivesCommand(collection, e))
            .filter(e -> e.activeEntity != null).forEach(e -> {
                Entity entity = player.level().getEntity(e.activeEntity);
                if (entity instanceof Mob mob && CompanionBrain.canAttack(mob, target)) {
                    dev.soulcatcherplus.SoulData.of(mob).putString(CompanionBrain.MODE, "FOLLOW"); mob.setTarget(target);
                }
            });
    }
    public static void open(ServerPlayer player) { SoulNetwork.open(player); }
    private static boolean receivesCommand(PlayerSouls collection, SoulEntry entry) {
        SoulEntry selected = collection.entries.get(collection.selected);
        return collection.commandGroup || (selected != null && selected.entityType.equals(entry.entityType));
    }
    private SoulService() {}
}
