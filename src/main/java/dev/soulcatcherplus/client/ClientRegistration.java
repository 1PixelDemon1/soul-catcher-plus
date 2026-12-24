// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.item.ForgottenSoulScroll;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientRegistration {
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) {
        event.register(ClientControls.COLLECTION);
        event.register(ClientControls.COMMAND_WHEEL);
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SoulCatcherPlus.SOUL_BOLT.get(), SoulBoltRenderer::new);
        event.registerBlockEntityRenderer(dev.soulcatcherplus.altar.SoulAltars.TILE.get(), SoulAltarRenderer::new);
        event.registerBlockEntityRenderer(dev.soulcatcherplus.furnace.SoulFurnaces.TILE.get(), SoulFurnaceRenderer::new);
        event.registerBlockEntityRenderer(dev.soulcatcherplus.flask.SoulFlasks.TILE.get(), SoulFlaskRenderer::new);
        event.registerBlockEntityRenderer(dev.soulcatcherplus.pylon.SoulPylons.TILE.get(), SoulPylonRenderer::new);
        event.registerBlockEntityRenderer(dev.soulcatcherplus.projector.SoulProjectors.TILE.get(), SoulProjectorRenderer::new);
        event.registerEntityRenderer(SoulCatcherPlus.REMNANT.get(), SoulRemnantRenderer::new);
        event.registerEntityRenderer(SoulCatcherPlus.SOUL_RAVEN.get(), SoulRavenRenderer::new);
        event.registerEntityRenderer(SoulCatcherPlus.SOUL_COURIER.get(), SoulCourierRenderer::new);
        event.registerEntityRenderer(SoulCatcherPlus.SOUL_SHAMAN.get(), SoulShamanRenderer::new);
        event.registerEntityRenderer(SoulCatcherPlus.SOUL_WYRM.get(), SoulWyrmRenderer::new);
    }
    @SubscribeEvent public static void additionalModels(net.minecraftforge.client.event.ModelEvent.RegisterAdditional event) {
        event.register(SoulFlaskRenderer.CONTENTS);
        event.register(SoulFlaskRenderer.INDICATOR);
        event.register(SoulPylonRenderer.SCROLL);
        event.register(SoulPylonRenderer.BOSS_SCROLL);
    }

    @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.altar.SoulAltars.MENU.get(), SoulAltarScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.furnace.SoulFurnaces.MENU.get(), SoulFurnaceScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.pylon.SoulPylons.MENU.get(), SoulPylonScreen::new);
            net.minecraft.client.gui.screens.MenuScreens.register(dev.soulcatcherplus.projector.SoulProjectors.MENU.get(), SoulProjectorScreen::new);
            SoulBowModels.register();
            ItemProperties.register(SoulCatcherPlus.FORGOTTEN_SOUL_SCROLL.get(), SoulCatcherPlus.SOUL_WYRM.getId(),
                (stack, world, user, seed) -> ForgottenSoulScroll.isWyrm(stack) ? 1 : 0);
        });
    }

    @SubscribeEvent public static void bakeModels(net.minecraftforge.client.event.ModelEvent.ModifyBakingResult event) {
        for (var item : java.util.List.of(SoulCatcherPlus.IRON_CAGE, SoulCatcherPlus.DIAMOND_CAGE, SoulCatcherPlus.NETHERITE_CAGE, SoulCatcherPlus.SUPREME_CAGE)) {
            var key = new net.minecraft.client.resources.model.ModelResourceLocation(item.getId(), "inventory");
            var sprite = event.getModels().get(key);
            if (sprite != null) event.getModels().put(key, new SoulCageBakedModel(sprite));
        }
    }
}
