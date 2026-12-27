// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.SoulCatcherPlus;

public final class ClientRegistration implements net.fabricmc.api.ClientModInitializer {
    @Override
    public void onInitializeClient() {
        dev.soulcatcherplus.network.SoulNetwork.Client.register();
        net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(ClientControls.COLLECTION);
        net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(ClientControls.COMMAND_WHEEL);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientControls.tick();
            SoulAppearances.tick();
            SoulMusic.tick();
            SoulDissolves.tick();
        });
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (stack.is(SoulCatcherPlus.SOUL_CONDUIT.get())) {
                lines.add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_conduit.hint")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
                lines.add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_conduit.slots")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            if (dev.soulcatcherplus.item.SoulMedium.isApplied(stack))
                lines.add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_medium",
                    dev.soulcatcherplus.item.SoulMedium.BASE_SLOTS).withStyle(net.minecraft.ChatFormatting.AQUA));
        });
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_BOLT.get(), SoulBoltRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(dev.soulcatcherplus.altar.SoulAltars.TILE.get(), SoulDeviceRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(dev.soulcatcherplus.furnace.SoulFurnaces.TILE.get(), SoulDeviceRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(dev.soulcatcherplus.flask.SoulFlasks.TILE.get(), SoulFlaskRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(dev.soulcatcherplus.pylon.SoulPylons.TILE.get(), context -> new SoulDeviceRenderer<>(context, true));
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(dev.soulcatcherplus.projector.SoulProjectors.TILE.get(), SoulProjectorRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.REMNANT.get(), SoulRemnantRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_RAVEN.get(), SoulRavenRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_COURIER.get(), SoulCourierRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_SHAMAN.get(), SoulShamanRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_WYRM.get(), SoulWyrmRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.altar.SoulAltars.MENU.get(), SoulAltarScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.furnace.SoulFurnaces.MENU.get(), SoulFurnaceScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.pylon.SoulPylons.MENU.get(), SoulPylonScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.projector.SoulProjectors.MENU.get(), SoulProjectorScreen::new);
    }
}
