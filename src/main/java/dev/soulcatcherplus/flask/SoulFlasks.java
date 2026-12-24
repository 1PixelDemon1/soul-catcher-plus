// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SoulFlasks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SoulCatcherPlus.ID);
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SoulCatcherPlus.ID);
    public static final RegistryObject<Block> BLOCK = BLOCKS.register("soul_flask", () -> new SoulFlaskBlock(BLOCKS.key("soul_flask")));
    public static final RegistryObject<Item> ITEM = SoulCatcherPlus.ITEMS.register("soul_flask",
        () -> new BlockItem(BLOCK.get(), new Item.Properties().useBlockDescriptionPrefix().setId(SoulCatcherPlus.ITEMS.key("soul_flask")).stacksTo(1)) {
            @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack, Item.TooltipContext context,
                    net.minecraft.world.item.component.TooltipDisplay display,
                    java.util.function.Consumer<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                tooltip.accept(SoulFlaskBlock.amount(SoulFlaskTile.itemEnergy(stack)));
            }
        });
    public static final RegistryObject<BlockEntityType<SoulFlaskTile>> TILE = TILES.register("soul_flask",
        () -> new BlockEntityType<>(SoulFlaskTile::new, java.util.Set.of(BLOCK.get())));

    public static void register(BusGroup bus) {
        BLOCKS.register(bus);
        TILES.register(bus);
    }
    private SoulFlasks() {}
}
