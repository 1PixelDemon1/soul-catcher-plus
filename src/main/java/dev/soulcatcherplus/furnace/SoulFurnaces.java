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
    public static final SoulRegistry.Entry<Block> BLOCK = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, "soul_fueled_furnace", () -> new SoulFurnaceBlock(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.BLOCK, "soul_fueled_furnace")));
    public static final SoulRegistry.Entry<Item> ITEM = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "soul_fueled_furnace",
        () -> new BlockItem(BLOCK.get(), new Item.Properties().useBlockDescriptionPrefix().setId(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.ITEM, BLOCK.getId().getPath()))));
    public static final SoulRegistry.Entry<BlockEntityType<SoulFurnaceTile>> TILE = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, "soul_fueled_furnace",
        () -> net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(SoulFurnaceTile::new, BLOCK.get()).build());
    public static final SoulRegistry.Entry<MenuType<SoulFurnaceMenu>> MENU = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.MENU, "soul_fueled_furnace",
        () -> new net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<>(SoulFurnaceMenu::new, net.minecraft.core.BlockPos.STREAM_CODEC));


    private SoulFurnaces() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
