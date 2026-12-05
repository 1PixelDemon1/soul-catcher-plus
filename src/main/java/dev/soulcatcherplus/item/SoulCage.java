// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.enchantment.SoulEnchantments;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Soul energy belongs to this non-stackable item, including when traded or upgraded. */
public final class SoulCage extends Item {
    public static final int UNLIMITED = Integer.MAX_VALUE;
    private static final String ENERGY = "SoulEnergy";
    private final int capacity;

    public SoulCage(int capacity, Properties properties) {
        super(properties.stacksTo(1));
        if (capacity < 1) throw new IllegalArgumentException("Soul cage capacity must be positive");
        this.capacity = capacity;
    }
    public static int capacity(ItemStack stack) {
        if (!(stack.getItem() instanceof SoulCage cage)) return 0;
        if (cage.capacity == UNLIMITED) return UNLIMITED;
        int level = SoulEnchantments.level(stack, SoulEnchantments.SOUL_CAPACITY.get());
        // Each level adds one third of the base capacity, rounding down only once.
        return (int)Math.min(Integer.MAX_VALUE, (long)cage.capacity * (3 + level) / 3);
    }
    public static int energy(ItemStack stack) {
        if (isUnlimited(stack)) return UNLIMITED;
        return stack.hasTag() ? Math.max(0, Math.min(capacity(stack), stack.getTag().getInt(ENERGY))) : 0;
    }
    /** Returns the stored amount after clamping to the container's capacity. */
    public static int setEnergy(ItemStack stack, int amount) {
        int capacity = capacity(stack);
        if (isUnlimited(stack)) return UNLIMITED;
        if (capacity == 0) return 0;
        int stored = Math.max(0, Math.min(capacity, amount));
        stack.getOrCreateTag().putInt(ENERGY, stored);
        return stored;
    }
    public static boolean isUnlimited(ItemStack stack) {
        return stack.getItem() instanceof SoulCage cage && cage.capacity == UNLIMITED;
    }
    public static String displayAmount(int amount) {
        return amount == UNLIMITED ? "∞" : Integer.toString(amount);
    }
    @Override public boolean isFoil(ItemStack stack) { return isUnlimited(stack) || super.isFoil(stack); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_cage.energy", displayAmount(energy(stack)), displayAmount(capacity(stack))));
    }
    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return dev.soulcatcherplus.client.SoulCageItemRenderer.getInstance();
            }
        });
    }
    @Override public boolean isEnchantable(ItemStack stack) { return stack.getCount() == 1; }
    @Override public int getEnchantmentValue() { return 10; }
    @Override public boolean isBarVisible(ItemStack stack) { return !isUnlimited(stack) && energy(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13f * energy(stack) / capacity(stack)); }
    @Override public int getBarColor(ItemStack stack) { return 0x26D9ED; }
}
