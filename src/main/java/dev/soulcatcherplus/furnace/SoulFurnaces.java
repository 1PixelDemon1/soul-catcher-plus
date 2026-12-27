// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.furnace;

import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SoulFurnaces {
    public static final SoulRegistry.Entry<Block> BLOCK = SoulRegistry.register(net.minecraft.core.Registry.BLOCK, "soul_fueled_furnace", SoulFurnaceBlock::new);
    public static final SoulRegistry.Entry<Item> ITEM = SoulRegistry.register(net.minecraft.core.Registry.ITEM, "soul_fueled_furnace",
        () -> new BlockItem(BLOCK.get(), new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB)));
    public static final SoulRegistry.Entry<BlockEntityType<SoulFurnaceTile>> TILE = SoulRegistry.register(net.minecraft.core.Registry.BLOCK_ENTITY_TYPE, "soul_fueled_furnace",
        () -> BlockEntityType.Builder.of(SoulFurnaceTile::new, BLOCK.get()).build(null));
    public static final SoulRegistry.Entry<MenuType<SoulFurnaceMenu>> MENU = SoulRegistry.register(net.minecraft.core.Registry.MENU, "soul_fueled_furnace",
        () -> new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<>(SoulFurnaceMenu::new));


    private SoulFurnaces() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
