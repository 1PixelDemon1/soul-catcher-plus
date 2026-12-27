// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.projector;

import net.minecraft.core.registries.BuiltInRegistries;
import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SoulProjectors {
    public static final SoulRegistry.Entry<Block> DARK = SoulRegistry.register(BuiltInRegistries.BLOCK, "soul_projector", SoulProjectorBlock::new);
    public static final SoulRegistry.Entry<Block> LIGHT = SoulRegistry.register(BuiltInRegistries.BLOCK, "quartz_soul_projector", SoulProjectorBlock::new);
    public static final SoulRegistry.Entry<Item> DARK_ITEM = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_projector",
        () -> new BlockItem(DARK.get(), new Item.Properties()));
    public static final SoulRegistry.Entry<Item> LIGHT_ITEM = SoulRegistry.register(BuiltInRegistries.ITEM, "quartz_soul_projector",
        () -> new BlockItem(LIGHT.get(), new Item.Properties()));
    public static final SoulRegistry.Entry<BlockEntityType<SoulProjectorTile>> TILE = SoulRegistry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "soul_projector",
        () -> BlockEntityType.Builder.of(SoulProjectorTile::new, DARK.get(), LIGHT.get()).build(null));
    public static final SoulRegistry.Entry<MenuType<SoulProjectorContainer>> MENU = SoulRegistry.register(BuiltInRegistries.MENU, "soul_projector",
        () -> new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<>(SoulProjectorContainer::new));
    private SoulProjectors() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
