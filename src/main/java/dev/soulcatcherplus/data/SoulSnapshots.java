// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.data;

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
    /** Bounded client-safe appearance, shared by collection previews and decorative projectors. */
    public static CompoundTag preview(SoulEntry entry) throws java.io.IOException {
        CompoundTag visual = sanitize(dev.soulcatcherplus.api.SoulAdapters.get(
            new net.minecraft.resources.ResourceLocation(entry.entityType)).previewData(entry.snapshot()));
        visual.remove("ForgeData"); visual.remove("ForgeCaps");
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        net.minecraft.nbt.NbtIo.write(visual, new java.io.DataOutputStream(bytes));
        return bytes.size() <= 16 * 1024 ? visual : new CompoundTag();
    }
    /** Construct a fresh visual when a third-party entity rejects client-side snapshot data. */
    public static Mob createPreview(EntityType<?> type, Level level, CompoundTag appearance) {
        if (type == null || !(type.create(level) instanceof Mob mob)) return null;
        try {
            mob.load(appearance.copy());
            return mob;
        } catch (RuntimeException error) {
            org.apache.logging.log4j.LogManager.getLogger().debug("Using default soul preview for {}", type, error);
            if (!(type.create(level) instanceof Mob fallback)) throw error;
            restorePreviewEquipment(fallback, appearance);
            return fallback;
        }
    }

    private static void restorePreviewEquipment(Mob mob, CompoundTag appearance) {
        var hands = appearance.getList("HandItems", 10);
        var armor = appearance.getList("ArmorItems", 10);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            var items = slot.getType() == EquipmentSlot.Type.HAND ? hands : armor;
            if (slot.getIndex() >= items.size()) continue;
            try {
                mob.setItemSlot(slot, ItemStack.of(items.getCompound(slot.getIndex())));
            } catch (RuntimeException error) {
                org.apache.logging.log4j.LogManager.getLogger().debug("Unable to load preview slot {}", slot, error);
            }
        }
    }

    public static CompoundTag sanitize(CompoundTag original) {
        CompoundTag tag = original.copy();
        for (String key : new String[]{"UUID", "Pos", "Motion", "Rotation", "Passengers", "Leash",
                "Brain", "DeathTime", "HurtTime", "HurtByTimestamp", "Health", "Fire",
                "FallDistance", "PortalCooldown", "SleepingX", "SleepingY", "SleepingZ"})
            tag.remove(key);
        CompoundTag forge = tag.getCompound("ForgeData");
        forge.getAllKeys().stream().filter(k -> k.startsWith("scp_")).collect(com.google.common.collect.ImmutableList.toImmutableList()).forEach(forge::remove);
        if (!forge.isEmpty()) tag.put("ForgeData", forge);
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
