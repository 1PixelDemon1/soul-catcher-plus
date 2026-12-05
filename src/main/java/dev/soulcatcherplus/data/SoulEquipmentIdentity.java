// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.data;

import com.google.common.hash.Funnels;
import com.google.common.hash.Hashing;
import com.google.common.collect.ImmutableSet;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraftforge.registries.ForgeRegistries;

/** Extracts item stacks from native and modded entity saves without knowing their slot layouts. */
final class SoulEquipmentIdentity {
    static final int HASH_BYTES = 32;
    private static final Identifier AIR = Identifier.withDefaultNamespace("air");

    static byte[] fromSnapshot(String entityType, CompoundTag snapshot) {
        boolean packAnimal = switch (entityType) {
            case "minecraft:donkey", "minecraft:mule", "minecraft:llama", "minecraft:trader_llama" -> true;
            default -> false;
        };
        CompoundTag equipment = new CompoundTag();
        CompoundTag attachments = new CompoundTag();
        if (packAnimal && snapshot.getBooleanOr("ChestedHorse", false)) attachments.putBoolean("Chest", true);
        if (("minecraft:pig".equals(entityType) || "minecraft:strider".equals(entityType))
                && snapshot.getBooleanOr("Saddle", false)) attachments.putBoolean("Saddle", true);
        equipment.put("Attachments", attachments);
        Set<String> cargoKeys = switch (entityType) {
            case "minecraft:donkey", "minecraft:mule", "minecraft:llama", "minecraft:trader_llama" -> ImmutableSet.of("Items");
            case "minecraft:villager", "minecraft:wandering_trader" -> ImmutableSet.of("Inventory", "Offers");
            case "minecraft:piglin", "minecraft:pillager" -> ImmutableSet.of("Inventory");
            default -> ImmutableSet.of();
        };
        equipment.put("Items", findInCompound(snapshot, cargoKeys));

        var hasher = Hashing.sha256().newHasher();
        try (DataOutputStream out = new DataOutputStream(Funnels.asOutputStream(hasher))) {
            writeCanonical(equipment, out);
        } catch (IOException error) {
            throw new IllegalArgumentException("Cannot encode soul equipment", error);
        }
        return hasher.hash().asBytes();
    }

    private static CompoundTag findInCompound(CompoundTag compound, Set<String> ignoredKeys) {
        CompoundTag found = new CompoundTag();
        for (String key : compound.keySet()) {
            if (ignoredKeys.contains(key)) continue;
            CompoundTag equipment = findItems(compound.get(key));
            if (!equipment.isEmpty()) found.put(key, equipment);
        }
        return found;
    }

    private static CompoundTag findItems(Tag value) {
        if (value instanceof CompoundTag compound) {
            if (compound.getString("id").isPresent() && compound.getIntOr("count", compound.getIntOr("Count", 1)) > 0) {
                Identifier id = Identifier.tryParse(compound.getStringOr("id", ""));
                if (id != null && !AIR.equals(id) && ForgeRegistries.ITEMS.containsKey(id)) {
                    return compound; // Keep the complete stack and its tags as a single value.
                }
            }
            return findInCompound(compound, ImmutableSet.of());
        }
        CompoundTag found = new CompoundTag();
        if (value instanceof ListTag list) {
            for (int index = 0; index < list.size(); index++) {
                Tag child = list.get(index);
                CompoundTag equipment = findItems(child);
                if (equipment.isEmpty()) continue;
                String key = "index:" + index;
                if (child instanceof CompoundTag compound && compound.getInt("Slot").isPresent()) {
                    String slot = "slot:" + compound.getIntOr("Slot", index);
                    if (!found.contains(slot)) key = slot;
                }
                found.put(key, equipment);
            }
        }
        return found;
    }

    private static void writeCanonical(Tag value, DataOutput out) throws IOException {
        out.writeByte(value.getId());
        if (value instanceof CompoundTag compound) {
            // NBT compound key order is arbitrary; item tag lists retain their original order.
            out.writeInt(compound.size());
            for (String key : new TreeSet<>(compound.keySet())) {
                out.writeUTF(key);
                writeCanonical(compound.get(key), out);
            }
        } else if (value instanceof ListTag list) {
            out.writeInt(list.size());
            for (Tag child : list) writeCanonical(child, out);
        } else {
            value.write(out);
        }
    }

    private SoulEquipmentIdentity() {}
}
