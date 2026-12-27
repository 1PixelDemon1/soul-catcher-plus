// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.item.ForgottenSoulScroll;
import net.minecraft.client.renderer.item.ItemProperties;

public final class ClientRegistration implements net.fabricmc.api.ClientModInitializer {
    @Override
    public void onInitializeClient() {
        dev.soulcatcherplus.network.SoulNetwork.Client.register();
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(ClientControls.COLLECTION);
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(ClientControls.COMMAND_WHEEL);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientControls.tick();
            SoulAppearances.tick();
            SoulMusic.tick();
            SoulDissolves.tick();
        });
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            if (stack.is(SoulCatcherPlus.SOUL_CONDUIT.get())) {
                lines.add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_conduit.hint")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
                lines.add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_conduit.slots")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            if (dev.soulcatcherplus.item.SoulMedium.isApplied(stack)) {
                lines.add(net.minecraft.network.chat.Component.translatable("item.soulcatcherplus.soul_medium",
                    dev.soulcatcherplus.item.SoulMedium.BASE_SLOTS).withStyle(net.minecraft.ChatFormatting.AQUA));
            }
        });
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_BOLT.get(), SoulBoltRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.soulcatcherplus.altar.SoulAltars.TILE.get(), SoulAltarRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.soulcatcherplus.furnace.SoulFurnaces.TILE.get(), SoulFurnaceRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.soulcatcherplus.flask.SoulFlasks.TILE.get(), SoulFlaskRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.soulcatcherplus.pylon.SoulPylons.TILE.get(), SoulPylonRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(dev.soulcatcherplus.projector.SoulProjectors.TILE.get(), SoulProjectorRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.REMNANT.get(), SoulRemnantRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_RAVEN.get(), SoulRavenRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_COURIER.get(), SoulCourierRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_SHAMAN.get(), SoulShamanRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SoulCatcherPlus.SOUL_WYRM.get(), SoulWyrmRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(SoulDissolves::render);
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_TRANSLUCENT.register(SoulWyrmVision::render);
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(
            dev.soulcatcherplus.flask.SoulFlasks.BLOCK.get(), net.minecraft.client.renderer.RenderType.translucent());
        registerModels();
        net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.altar.SoulAltars.MENU.get(), SoulAltarScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.furnace.SoulFurnaces.MENU.get(), SoulFurnaceScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.pylon.SoulPylons.MENU.get(), SoulPylonScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.projector.SoulProjectors.MENU.get(), SoulProjectorScreen::new);
        SoulBowModels.register();
        ItemProperties.register(SoulCatcherPlus.FORGOTTEN_SOUL_SCROLL.get(), SoulCatcherPlus.SOUL_WYRM.getId(),
            (stack, world, user, seed) -> ForgottenSoulScroll.isWyrm(stack) ? 1 : 0);
    }

    private static void registerModels() {
        net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin.register(context -> {
            for (var item : java.util.List.of(SoulCatcherPlus.IRON_SCYTHE, SoulCatcherPlus.DIAMOND_SCYTHE,
                    SoulCatcherPlus.NETHERITE_SCYTHE, SoulCatcherPlus.SUPREME_SCYTHE, SoulCatcherPlus.DEBUG_SOUL_SCYTHE)) {
                context.addModels(new net.minecraft.resources.ResourceLocation(SoulCatcherPlus.ID, "item/" + item.getId().getPath() + "_hand"));
            }
            context.addModels(SoulFlaskRenderer.CONTENTS, SoulFlaskRenderer.INDICATOR,
                SoulPylonRenderer.SCROLL, SoulPylonRenderer.BOSS_SCROLL);
        });
    }
}
