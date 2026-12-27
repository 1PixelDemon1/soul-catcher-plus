// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.pylon;

import dev.soulcatcherplus.item.SoulCage;
import dev.soulcatcherplus.item.SoulScroll;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.inventory.ContainerLevelAccess;

/** Server-owned slots; the client gets its own inventory mirror through normal container packets. */
public final class SoulPylonContainer extends AbstractContainerMenu {
    public static final int CAGE_X = 66, SCROLL_X = 146, CONTENT_Y = 49;
    public static final int TOGGLE_CHAIN = 0;
    private final DataSlot chainHidden;
    private static final int PLAYER_START = 2, PLAYER_END = 38;
    private final Container contents;
    private final ContainerLevelAccess access;

    public SoulPylonContainer(int id, Inventory player, net.minecraft.core.BlockPos openingPos) {
        this(id, player, new SimpleContainer(2), ContainerLevelAccess.create(player.player.level(), openingPos));
    }
    public SoulPylonContainer(int id, Inventory player, SoulPylonTile pylon) {
        this(id, player, pylon, ContainerLevelAccess.create(player.player.level(), pylon.getBlockPos()));
    }
    private SoulPylonContainer(int id, Inventory player, Container contents, ContainerLevelAccess access) {
        super(SoulPylons.MENU.get(), id);
        checkContainerSize(contents, 2);
        this.contents = contents;
        this.access = access;
        chainHidden = addDataSlot(contents instanceof SoulPylonTile tile ? new DataSlot() {
            public int get() { return tile.chainHidden() ? 1 : 0; }
            public void set(int value) {}
        } : DataSlot.standalone());
        addSlot(new PylonSlot(0, CAGE_X));
        addSlot(new PylonSlot(1, SCROLL_X));
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++)
            addSlot(new Slot(player, column + row * 9 + 9, 34 + column * 18, 119 + row * 18));
        for (int column = 0; column < 9; column++) addSlot(new Slot(player, column, 34 + column * 18, 177));
    }

    public ItemStack cage() { return contents.getItem(0); }
    public boolean chainHidden() { return chainHidden.get() != 0; }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (button != TOGGLE_CHAIN || player.isSpectator() || !stillValid(player)
                || !(contents instanceof SoulPylonTile tile) || !tile.canEdit()) return false;
        tile.toggleChain();
        return true;
    }
    public boolean complete() { return !contents.getItem(0).isEmpty() && !contents.getItem(1).isEmpty(); }
    @Override public boolean stillValid(Player player) {
        return contents.stillValid(player) && stillValid(access, player, SoulPylons.PYLON.get());
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot source = slots.get(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = source.getItem();
        ItemStack original = stack.copy();
        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof SoulCage) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof SoulScroll) {
            if (!moveItemStackTo(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else if (index < 29) {
            if (!moveItemStackTo(stack, 29, PLAYER_END, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PLAYER_START, 29, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.set(ItemStack.EMPTY);
        else source.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        source.onTake(player, stack);
        return original;
    }

    private final class PylonSlot extends Slot {
        private final int index;
        PylonSlot(int index, int x) { super(contents, index, x, CONTENT_Y); this.index = index; }
        @Override public int getMaxStackSize() { return 1; }
        @Override public boolean mayPlace(ItemStack stack) {
            return (index == 0 ? stack.getItem() instanceof SoulCage : stack.getItem() instanceof SoulScroll)
                && contents.canPlaceItem(index, stack);
        }
        @Override public boolean mayPickup(Player player) {
            return !player.isSpectator() && (!(contents instanceof SoulPylonTile pylon) || pylon.canEdit());
        }
    }
}
