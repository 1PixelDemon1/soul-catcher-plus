// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.data;

import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.resources.ResourceLocation;

/** Extracts item stacks from native and modded entity saves without knowing their slot layouts. */
final class SoulEquipmentIdentity {
    static final int HASH_BYTES = 32;
    private static final ResourceLocation AIR = new ResourceLocation("minecraft", "air");

    static byte[] fromSnapshot(String entityType, CompoundTag snapshot) {
        boolean packAnimal = switch (entityType) {
            case "minecraft:donkey", "minecraft:mule", "minecraft:llama", "minecraft:trader_llama" -> true;
            default -> false;
        };
        CompoundTag equipment = new CompoundTag();
        CompoundTag attachments = new CompoundTag();
        if (packAnimal && snapshot.getBoolean("ChestedHorse")) attachments.putBoolean("Chest", true);
        if (("minecraft:pig".equals(entityType) || "minecraft:strider".equals(entityType))
                && snapshot.getBoolean("Saddle")) attachments.putBoolean("Saddle", true);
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
        for (String key : compound.getAllKeys()) {
            if (ignoredKeys.contains(key)) continue;
            CompoundTag equipment = findItems(compound.get(key));
            if (!equipment.isEmpty()) found.put(key, equipment);
        }
        return found;
    }

    private static CompoundTag findItems(Tag value) {
        if (value instanceof CompoundTag compound) {
            if (compound.contains("id", 8) && compound.contains("Count", 99) && compound.getInt("Count") > 0) {
                ResourceLocation id = ResourceLocation.tryParse(compound.getString("id"));
                if (id != null && !AIR.equals(id) && BuiltInRegistries.ITEM.containsKey(id)) {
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
                if (child instanceof CompoundTag compound && compound.contains("Slot", 99)) {
                    String slot = "slot:" + compound.getInt("Slot");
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
            for (String key : new TreeSet<>(compound.getAllKeys())) {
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
