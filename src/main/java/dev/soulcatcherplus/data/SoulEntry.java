// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.data;

import dev.soulcatcherplus.entity.ForgottenForm;
import java.util.Arrays;
import net.minecraft.network.chat.Component;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

public final class SoulEntry {
    public static final String EQUIPMENT_IDENTITY_TAG = "EquipmentIdentity";
    public static final int DEFAULT_FOLLOW_TELEPORT = 16, MIN_FOLLOW_TELEPORT = 8, MAX_FOLLOW_TELEPORT = 128;
    public static final int AUTO_DISTANCE = 0, DEFAULT_AGGRESSION_DISTANCE = 64;
    public final UUID id;
    public final String entityType;
    public final String name;
    private CompoundTag snapshot;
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

    public SoulEntry(UUID id, String type, String name, CompoundTag snapshot, double maxHealth) {
        this(id, type, name, snapshot, maxHealth, new byte[0]);
    }

    public SoulEntry(UUID id, String type, String name, CompoundTag snapshot, double maxHealth, byte[] equipmentIdentity) {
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

    public Component displayName() {
        ForgottenForm form = forgottenForm();
        return form != null && !hasCustomName() ? Component.translatable(form.nameKey()) : Component.literal(name);
    }

    public CompoundTag snapshot() { return snapshot.copy(); }
    public boolean updateSnapshot(CompoundTag captured, double currentMaxHealth) {
        CompoundTag current = captured.copy();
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
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        dev.soulcatcherplus.data.SoulNbt.putUuid(tag, "Id", id); tag.putString("Type", entityType); tag.putString("Name", name);
        tag.put("Snapshot", snapshot.copy()); tag.putDouble("MaxHealth", maxHealth); tag.putInt("Cost", cost);
        tag.putByteArray(EQUIPMENT_IDENTITY_TAG, equipmentIdentity());
        if (activeEntity != null) SoulNbt.putUuid(tag, "Active", activeEntity);
        tag.putString("Dimension", dimension); tag.putLong("ReadyAt", readyAt);
        if (followTeleportDistance != AUTO_DISTANCE)
            tag.putInt("FollowTeleportDistance", followTeleportDistance);
        if (aggressionDistance != AUTO_DISTANCE) tag.putInt("AggressionDistance", aggressionDistance);
        return tag;
    }
    public static SoulEntry load(CompoundTag tag) {
        String type = tag.getStringOr("Type", "");
        double maxHealth = tag.contains("MaxHealth") ? tag.getDoubleOr("MaxHealth", 0d)
            : SoulBalance.legacyHealth(tag.getCompoundOrEmpty("Snapshot"), tag.getIntOr("Cost", 0));
        // Rebalance the built-in courier prototype without replacing its collection or summon identity.
        if (type.equals("soulcatcherplus:soul_courier") && maxHealth == 20)
            maxHealth = dev.soulcatcherplus.entity.SoulCourierEntity.MAX_HEALTH;
        CompoundTag snapshot = tag.getCompoundOrEmpty("Snapshot").copy();
        snapshot.merge(tag.getCompoundOrEmpty("SealedEquipment"));
        SoulEntry entry = new SoulEntry(SoulNbt.uuid(tag, "Id"), type, tag.getStringOr("Name", ""), snapshot, maxHealth,
            tag.getByteArray(EQUIPMENT_IDENTITY_TAG).orElseGet(() -> new byte[0]));
        if (SoulNbt.hasUuid(tag, "Active")) entry.activeEntity = SoulNbt.uuid(tag, "Active");
        entry.dimension = tag.getStringOr("Dimension", ""); entry.readyAt = tag.getLongOr("ReadyAt", 0L);
        entry.setFollowTeleportDistance(tag.getIntOr("FollowTeleportDistance", AUTO_DISTANCE));
        entry.setAggressionDistance(tag.getIntOr("AggressionDistance", AUTO_DISTANCE));
        return entry;
    }
}
