// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.companion;

import dev.soulcatcherplus.item.SoulCage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

/** Carried cages share their energy for player actions. */
public final class SoulCages {
    private static final int OFFHAND_SLOT = 40;
    private static final int NO_CAGE = -1, MULTIPLE_CAGES = -2;
    private static final int[] SLOTS = {OFFHAND_SLOT, 0, 1, 2, 3, 4, 5, 6, 7, 8};

    @com.github.bsideup.jabel.Desugar
    public record Pool(int energy, int capacity, int displaySlot) {
        public boolean present() { return capacity > 0; }
        public boolean unlimited() { return capacity == SoulCage.UNLIMITED; }
    }

    @com.github.bsideup.jabel.Desugar
    private record Debit(ItemStack cage, int amount) {}

    public static final class Payment {
        private final ServerPlayerEntity player;
        private final List<Debit> debits;
        private boolean refunded;

        private Payment(ServerPlayerEntity player, List<Debit> debits) {
            this.player = player;
            this.debits = debits;
        }

        public void refund() {
            if (refunded) return;
            refunded = true;
            int overflow = 0;
            for (Debit debit : debits) {
                int stored = SoulCage.energy(debit.cage());
                int accepted = Math.min(debit.amount(), SoulCage.capacity(debit.cage()) - stored);
                if (accepted > 0) SoulCage.setEnergy(debit.cage(), stored + accepted);
                overflow += debit.amount() - accepted;
            }
            if (overflow > 0) credit(player, overflow);
            player.inventory.setChanged();
        }
    }

    public static Pool pool(PlayerEntity player) {
        int energy = 0, capacity = 0, displaySlot = NO_CAGE;
        for (int slot : SLOTS) {
            ItemStack stack = player.inventory.getItem(slot);
            if (!(stack.getItem() instanceof SoulCage)) continue;
            displaySlot = displaySlot == NO_CAGE ? slot : MULTIPLE_CAGES;
            if (SoulCage.isUnlimited(stack)) {
                energy = capacity = SoulCage.UNLIMITED;
            } else if (capacity != SoulCage.UNLIMITED) {
                energy += SoulCage.energy(stack);
                capacity += SoulCage.capacity(stack);
            }
        }
        return new Pool(energy, capacity, displaySlot);
    }

    public static ITextComponent location(int slot) {
        if (slot == MULTIPLE_CAGES) return new TranslationTextComponent("screen.soulcatcherplus.cage_pool");
        if (slot == NO_CAGE) return new TranslationTextComponent("screen.soulcatcherplus.cage_missing");
        if (slot == OFFHAND_SLOT) return new TranslationTextComponent("screen.soulcatcherplus.cage_offhand");
        return new TranslationTextComponent("screen.soulcatcherplus.cage_slot", slot + 1);
    }

    public static boolean hasCage(PlayerEntity player) {
        for (int slot : SLOTS) {
            if (player.inventory.getItem(slot).getItem() instanceof SoulCage) return true;
        }
        return false;
    }

    public static boolean canSpend(PlayerEntity player, int amount) {
        if (amount <= 0) return false;
        for (int slot : SLOTS) {
            amount -= SoulCage.energy(player.inventory.getItem(slot));
            if (amount <= 0) return true;
        }
        return false;
    }

    /** Charge the whole cost or leave every cage untouched. The receipt tracks the actual item stacks. */
    public static Payment trySpend(ServerPlayerEntity player, int amount) {
        if (!canSpend(player, amount)) return null;
        for (int slot : SLOTS) {
            if (SoulCage.isUnlimited(player.inventory.getItem(slot))) return new Payment(player, java.util.Collections.emptyList());
        }
        List<Debit> debits = new ArrayList<>();
        for (int slot : SLOTS) {
            ItemStack cage = player.inventory.getItem(slot);
            int stored = SoulCage.energy(cage);
            int withdrawn = Math.min(amount, stored);
            if (withdrawn == 0) continue;
            SoulCage.setEnergy(cage, stored - withdrawn);
            debits.add(new Debit(cage, withdrawn));
            amount -= withdrawn;
            if (amount == 0) break;
        }
        player.inventory.setChanged();
        return new Payment(player, debits);
    }

    public static int set(ServerPlayerEntity player, int amount) {
        int remaining = Math.max(0, amount);
        int requested = remaining;
        for (int slot : SLOTS) {
            ItemStack cage = player.inventory.getItem(slot);
            if (cage.getItem() instanceof SoulCage && !SoulCage.isUnlimited(cage)) remaining -= SoulCage.setEnergy(cage, remaining);
        }
        player.inventory.setChanged();
        return requested - remaining;
    }

    /** Incoming energy fills the offhand, then spills into the hotbar from left to right. */
    public static int credit(ServerPlayerEntity player, int amount) {
        if (amount <= 0) return 0;
        int remaining = amount;
        for (int slot : SLOTS) {
            if (remaining == 0) break;
            ItemStack stack = player.inventory.getItem(slot);
            int stored = SoulCage.energy(stack);
            int accepted = Math.min(remaining, SoulCage.capacity(stack) - stored);
            if (accepted <= 0) continue;
            SoulCage.setEnergy(stack, stored + accepted);
            remaining -= accepted;
        }
        if (remaining < amount) player.inventory.setChanged();
        return amount - remaining;
    }

    private SoulCages() {}
}
