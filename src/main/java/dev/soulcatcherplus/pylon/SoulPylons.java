// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.pylon;

import net.minecraft.core.registries.BuiltInRegistries;
import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;

public final class SoulPylons {
    public static final SoulRegistry.Entry<Block> PYLON = SoulRegistry.register(BuiltInRegistries.BLOCK, "soul_pylon", SoulPylonBlock::new);
    public static final SoulRegistry.Entry<Item> ITEM = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_pylon",
        () -> new BlockItem(PYLON.get(), new Item.Properties()));
    public static final SoulRegistry.Entry<BlockEntityType<SoulPylonTile>> TILE = SoulRegistry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "soul_pylon",
        () -> BlockEntityType.Builder.of(SoulPylonTile::new, PYLON.get()).build(null));
    public static final SoulRegistry.Entry<MenuType<SoulPylonContainer>> MENU = SoulRegistry.register(BuiltInRegistries.MENU, "soul_pylon",
        () -> new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<>(SoulPylonContainer::new));
    private SoulPylons() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
