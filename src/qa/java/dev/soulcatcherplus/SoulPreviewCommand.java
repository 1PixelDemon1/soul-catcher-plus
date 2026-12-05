// SPDX-License-Identifier: MIT
package dev.soulcatcherplus;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.soulcatcherplus.companion.SoulService;
import dev.soulcatcherplus.data.*;
import dev.soulcatcherplus.item.SoulCage;
import dev.soulcatcherplus.world.AbandonedShrineFeature;
import java.util.*;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Compiled only with -PgameTests. Populates a local QA player's collection. */
@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID)
public final class SoulPreviewCommand {
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("soulcatcherqa").requires(s -> s.hasPermission(2))
            .executes(c -> populate(c.getSource(), false))
            .then(Commands.literal("--all").executes(c -> populate(c.getSource(), true)))
            .then(Commands.literal("raven").executes(c -> raven(c.getSource())))
            .then(Commands.literal("shrine").executes(c -> shrine(c.getSource()))));
    }

    private static int shrine(CommandSource source) {
        BlockPos center = new BlockPos(source.getPosition());
        if (!AbandonedShrineFeature.placeOnSurface(source.getLevel(), center, Rotation.NONE)) {
            source.sendFailure(new StringTextComponent("The shrine needs a clear, nearly level 5×5 patch of natural ground."));
            return 0;
        }
        source.sendSuccess(new StringTextComponent("Placed the abandoned soul shrine."), false);
        return 1;
    }

    private static int raven(CommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrException();
        PlayerSouls data = SoulService.data(player);
        String type = SoulCatcherPlus.SOUL_RAVEN.getId().toString();
        SoulEntry entry = data.entries.values().stream().filter(soul -> soul.entityType.equals(type)).findFirst().orElse(null);
        if (entry == null) {
            if (data.entries.size() >= PlayerSouls.MAX_ENTRIES) {
                SoulService.message(player, "collection_full");
                return 0;
            }
            dev.soulcatcherplus.entity.SoulRavenEntity sample = SoulCatcherPlus.SOUL_RAVEN.get().create(player.getLevel());
            if (sample == null) return 0;
            try {
                entry = new SoulEntry(UUID.randomUUID(), type, "Soul Raven",
                    SoulSnapshots.sanitize(sample.saveWithoutId(new net.minecraft.nbt.CompoundNBT())), 4.0);
                data.entries.put(entry.id, entry);
            } finally { sample.remove(); }
        }
        data.selected = entry.id;
        replaceItem(player, player.inventory.selected, new ItemStack(SoulCatcherPlus.SUPREME_SCYTHE.get()));
        prepareCage(player);
        SoulService.changed(player);
        source.sendSuccess(new net.minecraft.util.text.TranslationTextComponent("command.soulcatcherplus.qa.raven"), false);
        SoulService.open(player);
        return 1;
    }
    private static int populate(CommandSource source, boolean all) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrException();
        if (DebugSoulCollection.running(player)) {
            source.sendFailure(new net.minecraft.util.text.TranslationTextComponent("command.soulcatcherplus.qa.running"));
            return 0;
        }
        replaceItem(player, player.inventory.selected, new ItemStack(SoulCatcherPlus.SUPREME_SCYTHE.get()));
        prepareCage(player);
        SoulService.changed(player);
        if (all) return DebugSoulCollection.start(player) ? 1 : 0;
        DebugSoulCollection.Counts counts = new DebugSoulCollection.Counts();
        for (EntityType<?> type : com.google.common.collect.ImmutableList.of(EntityType.ZOMBIE, EntityType.SKELETON))
            counts.record(DebugSoulCollection.sample(player, type, mob -> {}));
        for (DyeColor color : com.google.common.collect.ImmutableList.of(DyeColor.CYAN, DyeColor.PURPLE))
            counts.record(DebugSoulCollection.sample(player, EntityType.SHEEP, mob -> { if (mob instanceof SheepEntity sheep) sheep.setColor(color); }));
        if (net.minecraftforge.fml.ModList.get().isLoaded("mowziesmobs"))
            counts.record(DebugSoulCollection.sample(player, ForgeRegistries.ENTITIES.getValue(
                new ResourceLocation("mowziesmobs", "ferrous_wroughtnaut")), mob -> {}));
        DebugSoulCollection.finish(player, counts, 0);
        return 1;
    }
    private static void prepareCage(ServerPlayerEntity player) {
        int slot = player.getOffhandItem().getItem() instanceof SoulCage ? 40 : -1;
        for (int i = 0; slot < 0 && i < 9; i++) {
            ItemStack stack = player.inventory.getItem(i);
            if (stack.isEmpty() || stack.getItem() instanceof SoulCage) { slot = i; break; }
        }
        if (slot < 0) slot = (player.inventory.selected + 1) % 9;
        if (player.inventory.getItem(slot).getItem() != SoulCatcherPlus.SUPREME_CAGE.get())
            replaceItem(player, slot, new ItemStack(SoulCatcherPlus.SUPREME_CAGE.get()));
        ItemStack cage = player.inventory.getItem(slot);
        SoulCage.setEnergy(cage, SoulCage.capacity(cage));
        player.inventory.setChanged();
    }
    private static void replaceItem(ServerPlayerEntity player, int slot, ItemStack replacement) {
        ItemStack previous = player.inventory.getItem(slot);
        player.inventory.setItem(slot, replacement);
        if (!previous.isEmpty()) player.inventory.placeItemBackInInventory(player.level, previous);
        player.inventory.setChanged();
    }
}
