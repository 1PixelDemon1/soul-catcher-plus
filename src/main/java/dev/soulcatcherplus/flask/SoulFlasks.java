// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntityType;

import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class SoulFlasks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SoulCatcherPlus.ID);
    public static final DeferredRegister<TileEntityType<?>> TILES = DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, SoulCatcherPlus.ID);

    public static final RegistryObject<Block> BLOCK = BLOCKS.register("soul_flask", SoulFlaskBlock::new);
    public static final RegistryObject<Item> ITEM = SoulCatcherPlus.ITEMS.register("soul_flask",
        () -> new BlockItem(BLOCK.get(), new Item.Properties().tab(SoulCatcherPlus.SOUL_TAB).stacksTo(1)));
    public static final RegistryObject<TileEntityType<SoulFlaskTile>> TILE = TILES.register("soul_flask",
        () -> TileEntityType.Builder.of(SoulFlaskTile::new, BLOCK.get()).build(null));
    public static void register(net.minecraftforge.eventbus.api.IEventBus bus) {
        BLOCKS.register(bus);
        TILES.register(bus);
    }
    private SoulFlasks() {}
}
