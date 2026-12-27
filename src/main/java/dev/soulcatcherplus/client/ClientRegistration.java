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
            if (dev.soulcatcherplus.item.SoulMedium.isApplied(stack)) {
                lines.add(new net.minecraft.network.chat.TranslatableComponent("item.soulcatcherplus.soul_medium",
                    dev.soulcatcherplus.item.SoulMedium.BASE_SLOTS).withStyle(net.minecraft.ChatFormatting.AQUA));
            }
        });
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(SoulCatcherPlus.SOUL_BOLT.get(), (dispatcher, context) -> new SoulBoltRenderer(dispatcher));
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(dev.soulcatcherplus.altar.SoulAltars.TILE.get(), SoulAltarRenderer::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(dev.soulcatcherplus.furnace.SoulFurnaces.TILE.get(), SoulFurnaceRenderer::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(dev.soulcatcherplus.flask.SoulFlasks.TILE.get(), SoulFlaskRenderer::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(dev.soulcatcherplus.pylon.SoulPylons.TILE.get(), SoulPylonRenderer::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.BlockEntityRendererRegistry.INSTANCE.register(dev.soulcatcherplus.projector.SoulProjectors.TILE.get(), SoulProjectorRenderer::new);
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(SoulCatcherPlus.REMNANT.get(), (dispatcher, context) -> new SoulRemnantRenderer(dispatcher));
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(SoulCatcherPlus.SOUL_RAVEN.get(), (dispatcher, context) -> new SoulRavenRenderer(dispatcher));
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(SoulCatcherPlus.SOUL_COURIER.get(), (dispatcher, context) -> new SoulCourierRenderer(dispatcher));
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(SoulCatcherPlus.SOUL_SHAMAN.get(), (dispatcher, context) -> new SoulShamanRenderer(dispatcher));
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(SoulCatcherPlus.SOUL_WYRM.get(), (dispatcher, context) -> new SoulWyrmRenderer(dispatcher));
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(SoulDissolves::render);
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_TRANSLUCENT.register(SoulWyrmVision::render);
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(
            dev.soulcatcherplus.flask.SoulFlasks.BLOCK.get(), net.minecraft.client.renderer.RenderType.translucent());
        registerModels();

            net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry.register(dev.soulcatcherplus.altar.SoulAltars.MENU.get(), SoulAltarScreen::new);
            net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry.register(dev.soulcatcherplus.furnace.SoulFurnaces.MENU.get(), SoulFurnaceScreen::new);
            net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry.register(dev.soulcatcherplus.pylon.SoulPylons.MENU.get(), SoulPylonScreen::new);
            net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry.register(dev.soulcatcherplus.projector.SoulProjectors.MENU.get(), SoulProjectorScreen::new);
            SoulBowModels.register();
            ItemProperties.register(SoulCatcherPlus.FORGOTTEN_SOUL_SCROLL.get(), SoulCatcherPlus.SOUL_WYRM.getId(),
                (stack, world, user) -> ForgottenSoulScroll.isWyrm(stack) ? 1 : 0);
    }

    private static void registerModels() {
        net.fabricmc.fabric.api.client.model.ModelLoadingRegistry.INSTANCE.registerModelProvider((manager, context) -> {
            for (var item : java.util.Arrays.asList(SoulCatcherPlus.IRON_SCYTHE, SoulCatcherPlus.DIAMOND_SCYTHE,
                    SoulCatcherPlus.NETHERITE_SCYTHE, SoulCatcherPlus.SUPREME_SCYTHE, SoulCatcherPlus.DEBUG_SOUL_SCYTHE)) {
                context.accept(new net.minecraft.resources.ResourceLocation(SoulCatcherPlus.ID, "item/" + item.getId().getPath() + "_hand"));
            }
            context.accept(SoulFlaskRenderer.CONTENTS);
            context.accept(SoulFlaskRenderer.INDICATOR);
            context.accept(SoulPylonRenderer.SCROLL);
            context.accept(SoulPylonRenderer.BOSS_SCROLL);
        });
    }
}
