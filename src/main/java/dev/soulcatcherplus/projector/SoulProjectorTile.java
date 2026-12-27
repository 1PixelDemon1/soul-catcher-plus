// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.projector;

import dev.soulcatcherplus.data.SoulEntry;
import dev.soulcatcherplus.data.SoulSnapshots;
import dev.soulcatcherplus.item.SoulScroll;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;

/** Real scroll storage; the filtered display payload never contains the captured mob's full snapshot. */
public final class SoulProjectorTile extends BlockEntity implements WorldlyContainer,
        net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory, BlockEntityClientSerializable {
    @Override public void writeScreenOpeningData(net.minecraft.server.level.ServerPlayer player, net.minecraft.network.FriendlyByteBuf data) {
        data.writeBlockPos(worldPosition);
    }

    private static final int[] NO_SLOTS = {};
    private ItemStack scroll = ItemStack.EMPTY;
    private CompoundTag projection = new CompoundTag();
    private ProjectorSettings settings = ProjectorSettings.DEFAULT;
    // A detached client-side visual is held by its tile, never by a global world-retaining cache.
    private Mob display;
    private boolean displayFailed, dismantling;

    public SoulProjectorTile() { super(SoulProjectors.TILE.get()); }
    public ProjectorSettings settings() { return settings; }
    public void setSettings(ProjectorSettings value) {
        if (level instanceof ServerLevel && value.valid() && !value.equals(settings)) { settings = value; changed(); }
    }
    @Override public Component getDisplayName() { return new TranslatableComponent(getBlockState().getBlock().getDescriptionId()); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SoulProjectorContainer(id, inventory, this);
    }
    @Override public int getContainerSize() { return 1; }
    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean isEmpty() { return scroll.isEmpty(); }
    @Override public ItemStack getItem(int slot) { return slot == 0 ? scroll : ItemStack.EMPTY; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return !dismantling && !isRemoved() && slot == 0 && stack.getItem() instanceof SoulScroll;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (dismantling || isRemoved() || slot != 0 || !stack.isEmpty() && !(stack.getItem() instanceof SoulScroll)) return;
        scroll = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        if (!scroll.isEmpty()) scroll.setCount(1);
        refreshProjection();
        changed();
    }
    @Override public ItemStack removeItem(int slot, int count) {
        if (dismantling || isRemoved() || slot != 0 || count <= 0) return ItemStack.EMPTY;
        ItemStack removed = scroll.split(count);
        if (scroll.isEmpty()) scroll = ItemStack.EMPTY;
        refreshProjection();
        changed();
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return removeItem(slot, 1); }
    @Override public void clearContent() { setItem(0, ItemStack.EMPTY); }
    @Override public int[] getSlotsForFace(Direction side) { return NO_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }
    @Override public boolean stillValid(Player player) {
        return !dismantling && !isRemoved() && level != null && player.level == level
            && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5) <= 64
            && level.hasChunkAt(worldPosition) && level.getBlockEntity(worldPosition) == this;
    }
    public void dropContents() {
        dismantling = true;
        ItemStack removed = scroll;
        scroll = ItemStack.EMPTY;
        projection = new CompoundTag();
        Block.popResource(level, worldPosition, removed);
    }
    private void refreshProjection() {
        projection = new CompoundTag();
        if (level instanceof ServerLevel world && scroll.getItem() instanceof SoulScroll item) {
            SoulEntry entry = item.readSoul(scroll, world);
            if (entry != null) {
                try {
                    projection.putString("Type", entry.entityType);
                    projection.put("Appearance", SoulSnapshots.preview(entry));
                } catch (RuntimeException | java.io.IOException error) {
                    projection = new CompoundTag();
                    org.apache.logging.log4j.LogManager.getLogger().warn("Unable to prepare soul projection", error);
                }
            }
        }
        display = null;
        displayFailed = false;
    }
    /** Created on the client only, never added to a level and never AI-ticked. */
    public Mob displayEntity() {
        if (level == null || !level.isClientSide || projection.isEmpty() || displayFailed) return null;
        if (display != null && display.level == level) return display;
        try {
            ResourceLocation id = ResourceLocation.tryParse(projection.getString("Type"));
            var type = id == null || !net.minecraft.core.Registry.ENTITY_TYPE.containsKey(id) ? null : net.minecraft.core.Registry.ENTITY_TYPE.getOptional(id).orElse(null);
            Mob mob = SoulSnapshots.createPreview(type, level, SoulSnapshots.sanitize(projection.getCompound("Appearance")));
            if (mob == null) { displayFailed = true; return null; }
            mob.setNoAi(true);
            mob.setHealth(mob.getMaxHealth());
            mob.setPos(0, 0, 0);
            display = mob;
            return mob;
        } catch (RuntimeException error) {
            displayFailed = true;
            org.apache.logging.log4j.LogManager.getLogger().warn("Unable to construct soul projection", error);
            return null;
        }
    }
    public void markDisplayFailed() { displayFailed = true; }
    private void changed() {
        setChanged();
        if (level instanceof ServerLevel) sync();
    }
    @Override public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        tag.put("Scroll", scroll.save(new CompoundTag()));
        tag.put("Projection", projection.copy()); tag.put("Settings", settings.save());
        return tag;
    }
    @Override public void load(BlockState state, CompoundTag tag) {
        super.load(state, tag);
        if (level == null || !level.isClientSide) {
            scroll = ItemStack.of(tag.getCompound("Scroll"));
            if (!(scroll.getItem() instanceof SoulScroll)) scroll = ItemStack.EMPTY;
        }
        readVisuals(tag);
    }

    @Override public CompoundTag toClientTag(CompoundTag tag) {
        tag.put("Projection", projection.copy()); tag.put("Settings", settings.save());
        return tag;
    }

    @Override public void fromClientTag(CompoundTag tag) {
        readVisuals(tag);
    }

    private void readVisuals(CompoundTag tag) {
        CompoundTag incoming = SoulEntry.migrateWyrm(tag.getCompound("Projection"));
        if (!incoming.equals(projection)) { display = null; displayFailed = false; }
        projection = incoming.copy();
        settings = ProjectorSettings.load(tag.getCompound("Settings"));
    }
}
