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
    public static final SoulRegistry.Entry<Block> DARK = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, "soul_projector", () -> new SoulProjectorBlock(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.BLOCK, "soul_projector")));
    public static final SoulRegistry.Entry<Block> LIGHT = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, "quartz_soul_projector", () -> new SoulProjectorBlock(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.BLOCK, "quartz_soul_projector")));
    public static final SoulRegistry.Entry<Item> DARK_ITEM = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "soul_projector",
        () -> new BlockItem(DARK.get(), new Item.Properties().useBlockDescriptionPrefix().setId(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.ITEM, DARK.getId().getPath()))));
    public static final SoulRegistry.Entry<Item> LIGHT_ITEM = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "quartz_soul_projector",
        () -> new BlockItem(LIGHT.get(), new Item.Properties().useBlockDescriptionPrefix().setId(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.ITEM, LIGHT.getId().getPath()))));
    public static final SoulRegistry.Entry<BlockEntityType<SoulProjectorTile>> TILE = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, "soul_projector",
        () -> net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(SoulProjectorTile::new, DARK.get(), LIGHT.get()).build());
    public static final SoulRegistry.Entry<MenuType<SoulProjectorContainer>> MENU = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.MENU, "soul_projector",
        () -> new net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<>(SoulProjectorContainer::new, net.minecraft.core.BlockPos.STREAM_CODEC));
    private SoulProjectors() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
