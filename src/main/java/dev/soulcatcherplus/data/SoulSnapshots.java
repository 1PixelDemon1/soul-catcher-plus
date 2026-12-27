// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.data;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Preserve mod-specific saved state, but never restore old identity/death/ownership. */
public final class SoulSnapshots {
    // Detached previews never join a level, but item renderers require a nonzero entity ID.
    private static final AtomicInteger NEXT_PREVIEW_ID = new AtomicInteger(-1);

    private static Mob newPreview(EntityType<?> type, Level level) {
        if (!(type.create(level, net.minecraft.world.entity.EntitySpawnReason.LOAD) instanceof Mob mob)) return null;
        mob.setId(NEXT_PREVIEW_ID.getAndDecrement());
        return mob;
    }

    public static CompoundTag preview(SoulEntry entry) throws java.io.IOException {
        var adapter = dev.soulcatcherplus.api.SoulAdapters.get(net.minecraft.resources.Identifier.parse(entry.entityType));
        CompoundTag tag = sanitize(adapter.previewData(entry.snapshot()));
        tag.remove("soulcatcherplus:data");
        tag.remove("ForgeCaps");
        var bytes = new java.io.ByteArrayOutputStream();
        net.minecraft.nbt.NbtIo.write(tag, new java.io.DataOutputStream(bytes));
        return bytes.size() <= 16 * 1024 ? tag : new CompoundTag();
    }

    /** Construct a fresh visual when a third-party entity rejects client-side snapshot data. */
    public static Mob createPreview(EntityType<?> type, Level level, CompoundTag appearance) {
        Mob mob = type == null ? null : newPreview(type, level);
        if (mob == null) return null;
        try {
            SoulNbt.restore(mob, appearance.copy());
            return mob;
        } catch (RuntimeException error) {
            org.apache.logging.log4j.LogManager.getLogger().debug("Using default soul preview for {}", type, error);
            Mob fallback = newPreview(type, level);
            if (fallback == null) throw error;
            restorePreviewEquipment(fallback, appearance);
            return fallback;
        }
    }

    private static void restorePreviewEquipment(Mob mob, CompoundTag appearance) {
        var input = net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, mob.registryAccess(), appearance);
        input.read("equipment", net.minecraft.world.entity.EntityEquipment.CODEC).ifPresent(equipment -> {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                try {
                    mob.setItemSlot(slot, equipment.get(slot));
                } catch (RuntimeException error) {
                    org.apache.logging.log4j.LogManager.getLogger().debug("Unable to load preview slot {}", slot, error);
                }
            }
        });
    }

    public static CompoundTag sanitize(CompoundTag original) {
        CompoundTag tag = original.copy();
        for (String key : new String[]{"UUID", "Pos", "Motion", "Rotation", "Passengers", "Leash",
                "Brain", "DeathTime", "HurtTime", "HurtByTimestamp", "Health", "Fire",
                "FallDistance", "PortalCooldown", "SleepingX", "SleepingY", "SleepingZ", "AbsorptionAmount",
                "fall_distance", "invulnerable_time", "leash", "sleeping_pos", "active_effects",
                "last_hurt_by_player", "last_hurt_by_player_memory_time", "last_hurt_by_mob",
                "ticks_since_last_hurt_by_mob", "current_impulse_context_reset_grace_time", "current_explosion_impact_pos"})
            tag.remove(key);
        CompoundTag forge = tag.getCompoundOrEmpty("soulcatcherplus:data");
        forge.keySet().stream().filter(k -> k.startsWith("scp_")).collect(com.google.common.collect.ImmutableList.toImmutableList()).forEach(forge::remove);
        if (!forge.isEmpty()) tag.put("soulcatcherplus:data", forge);
        tag.putBoolean("PersistenceRequired", true);
        tag.putBoolean("CanPickUpLoot", false);
        tag.putBoolean("NoAI", false);
        tag.putShort("DeathTime", (short) 0);
        tag.putShort("HurtTime", (short) 0);
        for (String key : new String[]{"HandDropChances", "ArmorDropChances"}) {
            ListTag drops = new ListTag();
            int size = key.startsWith("Hand") ? 2 : 4;
            for (int i = 0; i < size; i++) drops.add(FloatTag.valueOf(0));
            tag.put(key, drops);
        }
        // Temporary potion effects must not survive as permanent collection bonuses.
        tag.remove("ActiveEffects");
        return tag;
    }
    private SoulSnapshots() {}
}
