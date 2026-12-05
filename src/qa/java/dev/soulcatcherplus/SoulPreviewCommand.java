// SPDX-License-Identifier: MIT
package dev.soulcatcherplus;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.soulcatcherplus.api.SoulAdapters;
import dev.soulcatcherplus.companion.SoulService;
import dev.soulcatcherplus.data.*;
import dev.soulcatcherplus.item.SoulCage;
import dev.soulcatcherplus.world.AbandonedShrineFeature;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Compiled only with -PgameTests. Populates a local QA player's collection. */
@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID)
public final class SoulPreviewCommand {
    private static final int TYPES_PER_TICK = 8;
    private static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger();
    // Server-thread-only jobs, removed on completion, logout or server stop.
    private static final Map<MinecraftServer, Map<UUID, FillJob>> FILLS = new IdentityHashMap<>();

    private enum Result { ADDED, KNOWN, SKIPPED, FAILED, FULL }
    private static final class Counts {
        int added, known, skipped, failed;
        boolean full;
        void record(Result result) {
            switch (result) {
                case ADDED -> added++;
                case KNOWN -> known++;
                case SKIPPED -> skipped++;
                case FAILED -> failed++;
                case FULL -> full = true;
            }
        }
    }
    private static final class FillJob {
        final List<EntityType<?>> types = ForgeRegistries.ENTITY_TYPES.getValues().stream()
            .sorted(Comparator.comparing(type -> ForgeRegistries.ENTITY_TYPES.getKey(type).toString())).collect(com.google.common.collect.ImmutableList.toImmutableList());
        final Counts counts = new Counts();
        int next;
        boolean advance(ServerPlayer player) {
            for (int i = 0; i < TYPES_PER_TICK && next < types.size(); i++) {
                if (SoulService.data(player).entries.size() >= PlayerSouls.MAX_ENTRIES) {
                    counts.full = true;
                    break;
                }
                counts.record(sample(player, types.get(next++), mob -> {}));
                if (counts.full) break;
            }
            return counts.full || next == types.size();
        }
    }
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soulcatcherqa").requires(s -> s.hasPermission(2))
            .executes(c -> populate(c.getSource(), false))
            .then(Commands.literal("--all").executes(c -> populate(c.getSource(), true)))
            .then(Commands.literal("raven").executes(c -> raven(c.getSource())))
            .then(Commands.literal("shrine").executes(c -> shrine(c.getSource()))));
    }

    private static int raven(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerSouls data = SoulService.data(player);
        String type = SoulCatcherPlus.SOUL_RAVEN.getId().toString();
        SoulEntry entry = data.entries.values().stream().filter(soul -> soul.entityType.equals(type)).findFirst().orElse(null);
        if (entry == null) {
            if (data.entries.size() >= PlayerSouls.MAX_ENTRIES) {
                SoulService.message(player, "collection_full");
                return 0;
            }
            var sample = SoulCatcherPlus.SOUL_RAVEN.get().create(player.serverLevel());
            if (sample == null) return 0;
            try {
                entry = new SoulEntry(UUID.randomUUID(), type, "Soul Raven",
                    SoulSnapshots.sanitize(sample.saveWithoutId(new net.minecraft.nbt.CompoundTag())), 4.0);
                data.entries.put(entry.id, entry);
            } finally { sample.discard(); }
        }
        data.selected = entry.id;
        replaceItem(player, player.getInventory().selected, new ItemStack(SoulCatcherPlus.SUPREME_SCYTHE.get()));
        prepareCage(player);
        SoulService.changed(player);
        source.sendSuccess(() -> Component.translatable("command.soulcatcherplus.qa.raven"), false);
        SoulService.open(player);
        return 1;
    }

    private static int shrine(CommandSourceStack source) {
        BlockPos center = BlockPos.containing(source.getPosition());
        if (!AbandonedShrineFeature.placeOnSurface(source.getLevel(), center, Rotation.NONE)) {
            source.sendFailure(Component.literal("The shrine needs a clear, nearly level 5×5 patch of natural ground."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Placed the abandoned soul shrine."), false);
        return 1;
    }
    private static int populate(CommandSourceStack source, boolean all) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Map<UUID, FillJob> jobs = FILLS.get(player.server);
        if (jobs != null && jobs.containsKey(player.getUUID())) {
            source.sendFailure(Component.translatable("command.soulcatcherplus.qa.running"));
            return 0;
        }
        replaceItem(player, player.getInventory().selected, new ItemStack(SoulCatcherPlus.SUPREME_SCYTHE.get()));
        prepareCage(player);
        SoulService.changed(player);
        if (all) {
            FillJob job = new FillJob();
            FILLS.computeIfAbsent(player.server, server -> new LinkedHashMap<>()).put(player.getUUID(), job);
            source.sendSuccess(() -> Component.translatable("command.soulcatcherplus.qa.started", job.types.size()), false);
        } else {
            Counts counts = new Counts();
            for (EntityType<?> type : com.google.common.collect.ImmutableList.of(EntityType.ZOMBIE, EntityType.SKELETON))
                counts.record(sample(player, type, mob -> {}));
            for (DyeColor color : com.google.common.collect.ImmutableList.of(DyeColor.CYAN, DyeColor.PURPLE))
                counts.record(sample(player, EntityType.SHEEP, mob -> { if (mob instanceof Sheep sheep) sheep.setColor(color); }));
            if (net.minecraftforge.fml.ModList.get().isLoaded("mowziesmobs"))
                counts.record(sample(player, ForgeRegistries.ENTITY_TYPES.getValue(
                    new ResourceLocation("mowziesmobs", "ferrous_wroughtnaut")), mob -> {}));
            finish(player, counts, 0);
        }
        return 1;
    }
    private static void prepareCage(ServerPlayer player) {
        int slot = player.getOffhandItem().getItem() instanceof SoulCage ? 40 : -1;
        for (int i = 0; slot < 0 && i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || stack.getItem() instanceof SoulCage) { slot = i; break; }
        }
        if (slot < 0) slot = (player.getInventory().selected + 1) % 9;
        if (player.getInventory().getItem(slot).getItem() != SoulCatcherPlus.SUPREME_CAGE.get())
            replaceItem(player, slot, new ItemStack(SoulCatcherPlus.SUPREME_CAGE.get()));
        ItemStack cage = player.getInventory().getItem(slot);
        SoulCage.setEnergy(cage, SoulCage.capacity(cage));
        player.getInventory().setChanged();
    }
    private static void replaceItem(ServerPlayer player, int slot, ItemStack replacement) {
        ItemStack previous = player.getInventory().getItem(slot);
        player.getInventory().setItem(slot, replacement);
        if (!previous.isEmpty()) player.getInventory().placeItemBackInInventory(previous);
        player.getInventory().setChanged();
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        Map<UUID, FillJob> jobs = FILLS.get(server);
        if (jobs == null) return;
        var iterator = jobs.entrySet().iterator();
        while (iterator.hasNext()) {
            var pending = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(pending.getKey());
            if (player == null) { iterator.remove(); continue; }
            FillJob job = pending.getValue();
            if (job.advance(player)) {
                iterator.remove();
                finish(player, job.counts, job.types.size() - job.next);
            }
        }
        if (jobs.isEmpty()) FILLS.remove(server);
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) { FILLS.remove(event.getServer()); }

    private static Result sample(ServerPlayer player, EntityType<?> type, Consumer<Mob> configure) {
        if (type == null) return Result.SKIPPED;
        Entity sample = null;
        try {
            sample = type.create(player.serverLevel());
            if (!(sample instanceof Mob mob)) return Result.SKIPPED;
            if (mob instanceof Skeleton) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            configure.accept(mob);
            var adapter = SoulAdapters.get(mob);
            if (!SoulProfiles.get(mob).enabled() || !adapter.canCapture(mob, player)) return Result.SKIPPED;
            var entry = new SoulEntry(UUID.randomUUID(), ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()).toString(),
                mob.getName().getString(), SoulSnapshots.sanitize(adapter.capture(mob)), mob.getMaxHealth());
            var data = SoulService.data(player);
            if (data.entries.values().stream().anyMatch(existing -> SoulVariants.same(existing, entry))) return Result.KNOWN;
            if (data.entries.size() >= PlayerSouls.MAX_ENTRIES) return Result.FULL;
            data.entries.put(entry.id, entry);
            if (data.selected == null) data.selected = entry.id;
            SoulService.changed(player);
            return Result.ADDED;
        } catch (RuntimeException | LinkageError error) {
            LOGGER.warn("Unable to create QA soul sample for {}", ForgeRegistries.ENTITY_TYPES.getKey(type), error);
            return Result.FAILED;
        } finally {
            if (sample != null) {
                try { sample.discard(); }
                catch (RuntimeException | LinkageError error) {
                    LOGGER.warn("Unable to discard QA sample for {}", ForgeRegistries.ENTITY_TYPES.getKey(type), error);
                }
            }
        }
    }
    private static void finish(ServerPlayer player, Counts counts, int remaining) {
        player.sendSystemMessage(Component.translatable("command.soulcatcherplus.qa.finished",
            counts.added, counts.known, counts.skipped, counts.failed));
        if (counts.full) player.sendSystemMessage(Component.translatable("command.soulcatcherplus.qa.full", PlayerSouls.MAX_ENTRIES, remaining));
        SoulService.open(player);
    }
}
