// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.data;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.MobEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.FloatNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Preserve mod-specific saved state, but never restore old identity/death/ownership. */
public final class SoulSnapshots {
    private static final Logger LOGGER = LogManager.getLogger();

    /** Bounded client-safe appearance, shared by collection previews and decorative projectors. */
    public static CompoundNBT preview(SoulEntry entry) throws java.io.IOException {
        CompoundNBT visual = sanitize(dev.soulcatcherplus.api.SoulAdapters.get(
            new net.minecraft.util.ResourceLocation(entry.entityType)).previewData(entry.snapshot()));
        visual.remove("ForgeData"); visual.remove("ForgeCaps");
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        net.minecraft.nbt.CompressedStreamTools.write(visual, new java.io.DataOutputStream(bytes));
        return bytes.size() <= 16 * 1024 ? visual : new CompoundNBT();
    }

    /** Construct a detached visual without reusing a mob partially initialized by a failed NBT load. */
    public static MobEntity createPreview(EntityType<?> type, World world, CompoundNBT appearance) {
        if (type == null || !(type.create(world) instanceof MobEntity mob)) return null;
        try {
            mob.load(appearance.copy());
            return mob;
        } catch (RuntimeException error) {
            LOGGER.debug("Using default soul preview for {} after a client NBT load failed", type.getRegistryName(), error);
            if (!(type.create(world) instanceof MobEntity fallback)) throw error;
            restorePreviewEquipment(fallback, appearance);
            return fallback;
        }
    }

    private static void restorePreviewEquipment(MobEntity mob, CompoundNBT appearance) {
        ListNBT hands = appearance.getList("HandItems", 10);
        ListNBT armor = appearance.getList("ArmorItems", 10);
        for (EquipmentSlotType slot : EquipmentSlotType.values()) {
            ListNBT items = slot.getType() == EquipmentSlotType.Group.HAND ? hands : armor;
            if (slot.getIndex() >= items.size()) continue;
            try {
                mob.setItemSlot(slot, ItemStack.of(items.getCompound(slot.getIndex()).copy()));
            } catch (RuntimeException error) {
                LOGGER.debug("Unable to restore preview equipment for {} in slot {}", mob.getType().getRegistryName(), slot, error);
            }
        }
    }

    public static CompoundNBT sanitize(CompoundNBT original) {
        CompoundNBT tag = original.copy();
        for (String key : new String[]{"UUID", "Pos", "Motion", "Rotation", "Passengers", "Leash",
                "Brain", "DeathTime", "HurtTime", "HurtByTimestamp", "Health", "Fire",
                "FallDistance", "PortalCooldown", "SleepingX", "SleepingY", "SleepingZ"})
            tag.remove(key);
        CompoundNBT forge = tag.getCompound("ForgeData");
        forge.getAllKeys().stream().filter(k -> k.startsWith("scp_")).collect(com.google.common.collect.ImmutableList.toImmutableList()).forEach(forge::remove);
        if (!forge.isEmpty()) tag.put("ForgeData", forge);
        tag.putBoolean("PersistenceRequired", true);
        tag.putBoolean("CanPickUpLoot", false);
        tag.putBoolean("NoAI", false);
        tag.putShort("DeathTime", (short) 0);
        tag.putShort("HurtTime", (short) 0);
        for (String key : new String[]{"HandDropChances", "ArmorDropChances"}) {
            ListNBT drops = new ListNBT();
            int size = key.startsWith("Hand") ? 2 : 4;
            for (int i = 0; i < size; i++) drops.add(FloatNBT.valueOf(0));
            tag.put(key, drops);
        }
        // Temporary potion effects must not survive as permanent collection bonuses.
        tag.remove("ActiveEffects");
        return tag;
    }
    private SoulSnapshots() {}
}
