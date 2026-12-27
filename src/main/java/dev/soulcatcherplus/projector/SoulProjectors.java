// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.projector;

import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SoulProjectors {
    public static final SoulRegistry.Entry<Block> DARK = SoulRegistry.register(net.minecraft.core.Registry.BLOCK, "soul_projector", SoulProjectorBlock::new);
    public static final SoulRegistry.Entry<Block> LIGHT = SoulRegistry.register(net.minecraft.core.Registry.BLOCK, "quartz_soul_projector", SoulProjectorBlock::new);
    public static final SoulRegistry.Entry<Item> DARK_ITEM = SoulRegistry.register(net.minecraft.core.Registry.ITEM, "soul_projector",
        () -> new BlockItem(DARK.get(), new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB)));
    public static final SoulRegistry.Entry<Item> LIGHT_ITEM = SoulRegistry.register(net.minecraft.core.Registry.ITEM, "quartz_soul_projector",
        () -> new BlockItem(LIGHT.get(), new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB)));
    public static final SoulRegistry.Entry<BlockEntityType<SoulProjectorTile>> TILE = SoulRegistry.register(net.minecraft.core.Registry.BLOCK_ENTITY_TYPE, "soul_projector",
        () -> BlockEntityType.Builder.of(SoulProjectorTile::new, DARK.get(), LIGHT.get()).build(null));
    public static final SoulRegistry.Entry<MenuType<SoulProjectorContainer>> MENU = SoulRegistry.register(net.minecraft.core.Registry.MENU, "soul_projector",
        () -> new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<>(SoulProjectorContainer::new));
    private SoulProjectors() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
