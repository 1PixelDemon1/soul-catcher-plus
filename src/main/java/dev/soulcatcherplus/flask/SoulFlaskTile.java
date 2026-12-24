// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import dev.soulcatcherplus.item.SoulCage;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.math.MathHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;

public final class SoulFlaskTile extends TileEntity {
    public static final int CAPACITY = 5000;
    static final String ENERGY = "SoulEnergy";
    private int stored;

    public SoulFlaskTile() {
        super(SoulFlasks.TILE.get());
    }

    public int stored() { return stored; }

    static int readEnergy(CompoundNBT tag) {
        return tag == null ? 0 : MathHelper.clamp(tag.getInt(ENERGY), 0, CAPACITY);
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
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putInt(ENERGY, stored);
        return tag;
    }
    @Override public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        stored = readEnergy(tag);
    }
    @Override public CompoundNBT getUpdateTag() { return save(new CompoundNBT()); }
    @Override public SUpdateTileEntityPacket getUpdatePacket() { return new SUpdateTileEntityPacket(worldPosition, 0, getUpdateTag()); }
    @Override public void onDataPacket(NetworkManager network, SUpdateTileEntityPacket packet) { stored = readEnergy(packet.getTag()); }
}
