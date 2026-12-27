// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import dev.soulcatcherplus.item.SoulCage;
import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class SoulFlaskTile extends BlockEntity implements BlockEntityClientSerializable {
    public static final int CAPACITY = 5000;
    static final String ENERGY = "SoulEnergy";
    private int stored;

    public SoulFlaskTile() {
        super(SoulFlasks.TILE.get());
    }

    public int stored() { return stored; }

    static int readEnergy(CompoundTag tag) {
        return tag == null ? 0 : Mth.clamp(tag.getInt(ENERGY), 0, CAPACITY);
    }

    // A positive delta fills the flask. The debug cage is an inexhaustible source.
    boolean transfer(ItemStack cage, boolean deposit) {
        int energy = SoulCage.energy(cage);
        int delta = deposit ? Math.min(energy, CAPACITY - stored)
                            : -Math.min(stored, SoulCage.capacity(cage) - energy);
        if (delta == 0) return false;
        SoulCage.setEnergy(cage, energy - delta);
        updateEnergy(stored + delta);
        return true;
    }

    public boolean withdrawExact(int amount) {
        if (amount <= 0 || amount > stored) return false;
        updateEnergy(stored - amount);
        return true;
    }

    public void acceptOverflow(int amount) {
        if (amount > 0 && stored < CAPACITY) updateEnergy(stored + Math.min(amount, CAPACITY - stored));
    }

    private void updateEnergy(int value) {
        stored = value;
        setChanged();
        if (level instanceof ServerLevel) sync();
    }

    @Override public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        tag.putInt(ENERGY, stored);
        return tag;
    }

    @Override public void load(BlockState state, CompoundTag tag) {
        super.load(state, tag);
        stored = readEnergy(tag);
    }

    @Override public CompoundTag toClientTag(CompoundTag tag) {
        tag.putInt(ENERGY, stored);
        return tag;
    }

    @Override public void fromClientTag(CompoundTag tag) {
        stored = readEnergy(tag);
    }
}
