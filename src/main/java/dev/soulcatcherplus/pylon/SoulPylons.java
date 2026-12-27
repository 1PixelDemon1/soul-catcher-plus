// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.pylon;

import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;

public final class SoulPylons {
    public static final SoulRegistry.Entry<Block> PYLON = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, "soul_pylon", () -> new SoulPylonBlock(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.BLOCK, "soul_pylon")));
    public static final SoulRegistry.Entry<Item> ITEM = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "soul_pylon",
        () -> new BlockItem(PYLON.get(), new Item.Properties().useBlockDescriptionPrefix().setId(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.ITEM, PYLON.getId().getPath()))));
    public static final SoulRegistry.Entry<BlockEntityType<SoulPylonTile>> TILE = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, "soul_pylon",
        () -> net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(SoulPylonTile::new, PYLON.get()).build());
    public static final SoulRegistry.Entry<MenuType<SoulPylonContainer>> MENU = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.MENU, "soul_pylon",
        () -> new net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<>(SoulPylonContainer::new, net.minecraft.core.BlockPos.STREAM_CODEC));
    private SoulPylons() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
