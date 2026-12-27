// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.altar;

import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SoulAltars {
    public static final SoulRegistry.Entry<Block> BLOCK = SoulRegistry.register(net.minecraft.core.Registry.BLOCK, "soul_transfer_altar", SoulAltarBlock::new);
    public static final SoulRegistry.Entry<Item> ITEM = SoulRegistry.register(net.minecraft.core.Registry.ITEM, "soul_transfer_altar",
        () -> new BlockItem(BLOCK.get(), new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB)));
    public static final SoulRegistry.Entry<BlockEntityType<SoulAltarTile>> TILE = SoulRegistry.register(net.minecraft.core.Registry.BLOCK_ENTITY_TYPE, "soul_transfer_altar",
        () -> BlockEntityType.Builder.of(SoulAltarTile::new, BLOCK.get()).build(null));
    public static final SoulRegistry.Entry<MenuType<SoulAltarMenu>> MENU = SoulRegistry.register(net.minecraft.core.Registry.MENU, "soul_transfer_altar",
        () -> new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<>(SoulAltarMenu::new));


    private SoulAltars() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
