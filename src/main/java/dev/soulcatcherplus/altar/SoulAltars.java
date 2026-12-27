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
    public static final SoulRegistry.Entry<Block> BLOCK = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, "soul_transfer_altar", () -> new SoulAltarBlock(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.BLOCK, "soul_transfer_altar")));
    public static final SoulRegistry.Entry<Item> ITEM = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "soul_transfer_altar",
        () -> new BlockItem(BLOCK.get(), new Item.Properties().useBlockDescriptionPrefix().setId(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.ITEM, BLOCK.getId().getPath()))));
    public static final SoulRegistry.Entry<BlockEntityType<SoulAltarTile>> TILE = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, "soul_transfer_altar",
        () -> net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(SoulAltarTile::new, BLOCK.get()).build());
    public static final SoulRegistry.Entry<MenuType<SoulAltarMenu>> MENU = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.MENU, "soul_transfer_altar",
        () -> new net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<>(SoulAltarMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));


    private SoulAltars() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
