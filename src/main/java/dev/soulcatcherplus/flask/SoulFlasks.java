// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SoulFlasks {
    public static final SoulRegistry.Entry<Block> BLOCK = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, "soul_flask", () -> new SoulFlaskBlock(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.BLOCK, "soul_flask")));
    public static final SoulRegistry.Entry<Item> ITEM = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, "soul_flask",
        () -> new BlockItem(BLOCK.get(), new Item.Properties().useBlockDescriptionPrefix().setId(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.ITEM, "soul_flask")).stacksTo(1)) {
            @Override public void appendHoverText(net.minecraft.world.item.ItemStack stack, Item.TooltipContext context,
                    net.minecraft.world.item.component.TooltipDisplay display,
                    java.util.function.Consumer<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
                tooltip.accept(SoulFlaskBlock.amount(SoulFlaskTile.itemEnergy(stack)));
            }
        });
    public static final SoulRegistry.Entry<BlockEntityType<SoulFlaskTile>> TILE = SoulRegistry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE, "soul_flask",
        () -> net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(SoulFlaskTile::new, BLOCK.get()).build());


    private SoulFlasks() {}

    // Trigger static registry entries during mod initialization.
    public static void register() {}
}
