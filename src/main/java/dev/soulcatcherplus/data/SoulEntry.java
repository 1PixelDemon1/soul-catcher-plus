// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.data;

import dev.soulcatcherplus.entity.ForgottenForm;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;

public final class SoulEntry {
    public static final String LEGACY_WORM = "soulcatcherplus:void_worm";

    public static String currentType(String type) {
        return LEGACY_WORM.equals(type) ? "soulcatcherplus:soul_wyrm" : type;
    }

    /** Soul payloads store their own type and display name outside Forge's entity registry. */
    public static CompoundNBT migrateWyrm(CompoundNBT tag) {
        if (!LEGACY_WORM.equals(tag.getString("Type"))) return tag;
        CompoundNBT updated = tag.copy();
        updated.putString("Type", currentType(LEGACY_WORM));
        String oldName = tag.getString("Name");
        if (!tag.getCompound("Snapshot").contains("CustomName")
                && ("Void Worm".equals(oldName) || "Пустотный червь".equals(oldName)
                    || "entity.soulcatcherplus.void_worm".equals(oldName))) {
            updated.putString("Name", new TranslationTextComponent("entity.soulcatcherplus.soul_wyrm").getString());
        }
        return updated;
    }

    public static final String EQUIPMENT_IDENTITY_TAG = "EquipmentIdentity";
    public static final int DEFAULT_FOLLOW_TELEPORT = 16, MIN_FOLLOW_TELEPORT = 8, MAX_FOLLOW_TELEPORT = 128;
    public static final int AUTO_DISTANCE = 0, DEFAULT_AGGRESSION_DISTANCE = 64;
    public final UUID id;
    public final String entityType;
    public final String name;
    private CompoundNBT snapshot;
    private final byte[] equipmentIdentity;
    public double maxHealth;
    public int cost;
    public UUID activeEntity;
    public String dimension = "";
    public long readyAt;
    private int followTeleportDistance = AUTO_DISTANCE;
    private int aggressionDistance = AUTO_DISTANCE;

    public int followTeleportDistance() { return followTeleportDistance; }
    public int aggressionDistance() { return aggressionDistance; }
    private static boolean validDistance(int distance) {
        return distance == AUTO_DISTANCE || (distance >= MIN_FOLLOW_TELEPORT && distance <= MAX_FOLLOW_TELEPORT);
    }
    public boolean setFollowTeleportDistance(int distance) {
        if (!validDistance(distance) || distance == followTeleportDistance) return false;
        followTeleportDistance = distance;
        return true;
    }
    public boolean setAggressionDistance(int distance) {
        if (!validDistance(distance) || distance == aggressionDistance) return false;
        aggressionDistance = distance;
        return true;
    }

    public SoulEntry(UUID id, String type, String name, CompoundNBT snapshot, double maxHealth) {
        this(id, type, name, snapshot, maxHealth, new byte[0]);
    }

    public SoulEntry(UUID id, String type, String name, CompoundNBT snapshot, double maxHealth, byte[] equipmentIdentity) {
        this.id = id; this.entityType = type; this.name = name;
        this.snapshot = snapshot.copy(); this.maxHealth = SoulBalance.health(maxHealth);
        this.equipmentIdentity = equipmentIdentity.length == SoulEquipmentIdentity.HASH_BYTES
            ? equipmentIdentity.clone() : SoulEquipmentIdentity.fromSnapshot(type, this.snapshot);
        this.cost = SoulBalance.summonCost(this.maxHealth);
    }
    public byte[] equipmentIdentity() { return equipmentIdentity.clone(); }
    boolean hasSameEquipment(SoulEntry other) { return Arrays.equals(equipmentIdentity, other.equipmentIdentity); }
    public boolean hasCustomName() { return snapshot.contains("CustomName"); }
    public ForgottenForm forgottenForm() { return ForgottenForm.from(entityType, snapshot); }
    public ITextComponent displayName() {
        ForgottenForm form = forgottenForm();
        return form != null && !hasCustomName()
            ? new TranslationTextComponent(form.nameKey()) : new StringTextComponent(name);
    }
    public CompoundNBT snapshot() { return snapshot.copy(); }
    public boolean updateSnapshot(CompoundNBT captured, double currentMaxHealth) {
        CompoundNBT current = captured.copy();
        // The live name includes a generated owner prefix. Keep the collection name.
        for (String key : new String[]{"CustomName", "CustomNameVisible"}) {
            if (snapshot.contains(key)) current.put(key, snapshot.get(key).copy());
            else current.remove(key);
        }
        double health = SoulBalance.health(currentMaxHealth);
        if (current.equals(snapshot) && health == maxHealth) return false;
        snapshot = current;
        maxHealth = health;
        cost = SoulBalance.summonCost(health);
        return true;
    }
    public CompoundNBT save() {
        CompoundNBT tag = new CompoundNBT();
        tag.putUUID("Id", id); tag.putString("Type", entityType); tag.putString("Name", name);
        tag.put("Snapshot", snapshot.copy()); tag.putDouble("MaxHealth", maxHealth); tag.putInt("Cost", cost);
        tag.putByteArray(EQUIPMENT_IDENTITY_TAG, equipmentIdentity());
        if (activeEntity != null) tag.putUUID("Active", activeEntity);
        tag.putString("Dimension", dimension); tag.putLong("ReadyAt", readyAt);
        if (followTeleportDistance != AUTO_DISTANCE)
            tag.putInt("FollowTeleportDistance", followTeleportDistance);
        if (aggressionDistance != AUTO_DISTANCE) tag.putInt("AggressionDistance", aggressionDistance);
        return tag;
    }
    public static SoulEntry load(CompoundNBT tag) {
        tag = migrateWyrm(tag);
        String type = tag.getString("Type");
        double maxHealth = tag.contains("MaxHealth") ? tag.getDouble("MaxHealth")
            : SoulBalance.legacyHealth(tag.getCompound("Snapshot"), tag.getInt("Cost"));
        // Rebalance the built-in courier prototype without replacing its collection or summon identity.
        if (type.equals("soulcatcherplus:soul_courier") && maxHealth == 20)
            maxHealth = dev.soulcatcherplus.entity.SoulCourierEntity.MAX_HEALTH;
        // Preserve equipment saved by the previous experimental seal in the unified snapshot.
        CompoundNBT snapshot = tag.getCompound("Snapshot").copy();
        if (tag.contains("SealedEquipment", 10)) snapshot.merge(tag.getCompound("SealedEquipment"));
        SoulEntry entry = new SoulEntry(tag.getUUID("Id"), type, tag.getString("Name"), snapshot, maxHealth,
            tag.getByteArray(EQUIPMENT_IDENTITY_TAG));
        if (tag.hasUUID("Active")) entry.activeEntity = tag.getUUID("Active");
        entry.dimension = tag.getString("Dimension"); entry.readyAt = tag.getLong("ReadyAt");
        entry.setFollowTeleportDistance(tag.getInt("FollowTeleportDistance"));
        entry.setAggressionDistance(tag.getInt("AggressionDistance"));
        return entry;
    }
}
