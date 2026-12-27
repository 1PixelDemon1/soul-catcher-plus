// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import net.minecraft.core.registries.BuiltInRegistries;
import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SoulFlasks {
    public static final SoulRegistry.Entry<Block> BLOCK = SoulRegistry.register(BuiltInRegistries.BLOCK, "soul_flask", SoulFlaskBlock::new);
    public static final SoulRegistry.Entry<Item> ITEM = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_flask",
        () -> new BlockItem(BLOCK.get(), new Item.Properties().stacksTo(1)));
    public static final SoulRegistry.Entry<BlockEntityType<SoulFlaskTile>> TILE = SoulRegistry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "soul_flask",
        () -> BlockEntityType.Builder.of(SoulFlaskTile::new, BLOCK.get()).build(null));


    private SoulFlasks() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
