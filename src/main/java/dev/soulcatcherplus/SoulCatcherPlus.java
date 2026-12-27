// SPDX-License-Identifier: MIT
package dev.soulcatcherplus;

import net.minecraft.core.registries.BuiltInRegistries;
import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import dev.soulcatcherplus.entity.SoulWyrmAdapter;

import dev.soulcatcherplus.entity.SoulBoltEntity;

import dev.soulcatcherplus.entity.*;
import dev.soulcatcherplus.api.SoulAdapters;
import dev.soulcatcherplus.item.SoulScroll;
import dev.soulcatcherplus.item.ForgottenSoulScroll;
import dev.soulcatcherplus.item.InactiveSoulScroll;
import dev.soulcatcherplus.loot.ForgottenSoulLoot;
import dev.soulcatcherplus.config.SoulClientConfig;
import dev.soulcatcherplus.enchantment.SoulEnchantments;
import dev.soulcatcherplus.item.SoulScythe;
import dev.soulcatcherplus.item.SoulCage;
import dev.soulcatcherplus.item.ScytheTier;
import dev.soulcatcherplus.network.SoulNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class SoulCatcherPlus implements net.fabricmc.api.ModInitializer {
    public static final String ID = "soulcatcherplus";
    // Preserve the original registry ID so existing iron scythes remain usable.
    public static final SoulRegistry.Entry<Item> IRON_SCYTHE = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_scythe", () -> new SoulScythe(ScytheTier.IRON));
    public static final SoulRegistry.Entry<Item> DIAMOND_SCYTHE = SoulRegistry.register(BuiltInRegistries.ITEM, "diamond_soul_scythe", () -> new SoulScythe(ScytheTier.DIAMOND));
    public static final SoulRegistry.Entry<Item> NETHERITE_SCYTHE = SoulRegistry.register(BuiltInRegistries.ITEM, "netherite_soul_scythe", () -> new SoulScythe(ScytheTier.NETHERITE));
    public static final SoulRegistry.Entry<Item> SUPREME_SCYTHE = SoulRegistry.register(BuiltInRegistries.ITEM, "supreme_soul_scythe", () -> new SoulScythe(ScytheTier.SUPREME));
    public static final SoulRegistry.Entry<Item> DEBUG_SOUL_SCYTHE = SoulRegistry.register(BuiltInRegistries.ITEM, "debug_soul_scythe", () -> new SoulScythe(ScytheTier.DEBUG));
    public static final SoulRegistry.Entry<Item> IRON_CAGE = SoulRegistry.register(BuiltInRegistries.ITEM, "iron_soul_cage", () -> new SoulCage(150, new Item.Properties()));
    public static final SoulRegistry.Entry<Item> DIAMOND_CAGE = SoulRegistry.register(BuiltInRegistries.ITEM, "diamond_soul_cage", () -> new SoulCage(400, new Item.Properties()));
    public static final SoulRegistry.Entry<Item> NETHERITE_CAGE = SoulRegistry.register(BuiltInRegistries.ITEM, "netherite_soul_cage", () -> new SoulCage(1000, new Item.Properties().fireResistant()));
    public static final SoulRegistry.Entry<Item> SUPREME_CAGE = SoulRegistry.register(BuiltInRegistries.ITEM, "supreme_soul_cage", () -> new SoulCage(2000, new Item.Properties()));
    public static final SoulRegistry.Entry<Item> DEBUG_SOUL_CAGE = SoulRegistry.register(BuiltInRegistries.ITEM, "debug_soul_cage",
        () -> new SoulCage(SoulCage.UNLIMITED, new Item.Properties()));
    public static final SoulRegistry.Entry<Item> DEBUG_SOUL_SCROLL = SoulRegistry.register(BuiltInRegistries.ITEM, "debug_soul_scroll",
        () -> new dev.soulcatcherplus.item.DebugSoulScroll(new Item.Properties()));
    public static final SoulRegistry.Entry<Item> SOUL_SCROLL = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_scroll", SoulScroll::new);
    public static final SoulRegistry.Entry<Item> BOSS_SOUL_SCROLL = SoulRegistry.register(BuiltInRegistries.ITEM, "boss_soul_scroll", () -> new SoulScroll(() -> EntityType.WITHER, net.minecraft.world.item.Rarity.EPIC));
    public static final SoulRegistry.Entry<ForgottenSoulScroll> FORGOTTEN_SOUL_SCROLL = SoulRegistry.register(BuiltInRegistries.ITEM, "forgotten_soul_scroll", ForgottenSoulScroll::new);
    public static final SoulRegistry.Entry<Item> INACTIVE_SOUL_SCROLL = SoulRegistry.register(BuiltInRegistries.ITEM, "inactive_soul_scroll", InactiveSoulScroll::new);
    public static final SoulRegistry.Entry<Item> COURIER_SOUL_SCROLL = SoulRegistry.register(BuiltInRegistries.ITEM, "courier_soul_scroll", () -> new SoulScroll(() -> SoulCatcherPlus.SOUL_COURIER.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    /** Display-only item for the tab icon; omitted from the tab's obtainable equipment. */
    public static final SoulRegistry.Entry<Item> SOUL_ICON = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_icon", () -> new Item(new Item.Properties()));
    public static final SoulRegistry.Entry<Item> SOUL_SACRIFICE_TOTEM = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_sacrifice_totem",
        () -> new dev.soulcatcherplus.item.SoulItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final SoulRegistry.Entry<Item> SOULBOUND_HOE = SoulRegistry.register(BuiltInRegistries.ITEM, "soulbound_hoe",
        () -> new dev.soulcatcherplus.item.SoulboundHoe(new Item.Properties()));
    public static final SoulRegistry.Entry<Item> SOUL_ENERGY_BOW = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_energy_bow",
        () -> new dev.soulcatcherplus.item.SoulEnergyBow(new Item.Properties().durability(384)));
    public static final SoulRegistry.Entry<Item> SOUL_SEAL = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_seal",
        () -> new dev.soulcatcherplus.item.SoulSeal(new Item.Properties()));
    public static final SoulRegistry.Entry<Item> SOUL_CONDUIT = SoulRegistry.register(BuiltInRegistries.ITEM, "soul_conduit",
        () -> new Item(new Item.Properties()));
    /** Compatibility alias for the original iron scythe. */
    public static final SoulRegistry.Entry<Item> SCYTHE = IRON_SCYTHE;
    public static final SoulRegistry.Entry<CreativeModeTab> SOUL_TAB = SoulRegistry.register(BuiltInRegistries.CREATIVE_MODE_TAB, "soulcatcherplus", () ->
        net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.soulcatcherplus"))
            .icon(() -> new ItemStack(SOUL_ICON.get()))
            .displayItems((parameters, output) -> {
                // Keep the 1.16.5 creative tab order.
                output.accept(IRON_SCYTHE.get());
                output.accept(DIAMOND_SCYTHE.get());
                output.accept(NETHERITE_SCYTHE.get());
                output.accept(SUPREME_SCYTHE.get());
                output.accept(DEBUG_SOUL_SCYTHE.get());
                output.accept(IRON_CAGE.get());
                output.accept(DIAMOND_CAGE.get());
                output.accept(NETHERITE_CAGE.get());
                output.accept(SUPREME_CAGE.get());
                output.accept(SOUL_SCROLL.get());
                output.accept(DEBUG_SOUL_CAGE.get());
                output.accept(DEBUG_SOUL_SCROLL.get());
                output.accept(BOSS_SOUL_SCROLL.get());
                output.accept(INACTIVE_SOUL_SCROLL.get());
                for (ItemStack scroll : FORGOTTEN_SOUL_SCROLL.get().creativeVariants()) {
                    output.accept(scroll);
                }
                output.accept(SOUL_SACRIFICE_TOTEM.get());
                output.accept(SOULBOUND_HOE.get());
                output.accept(SOUL_ENERGY_BOW.get());
                output.accept(SOUL_SEAL.get());
                output.accept(SOUL_CONDUIT.get());
                output.accept(dev.soulcatcherplus.flask.SoulFlasks.ITEM.get());
                output.accept(dev.soulcatcherplus.pylon.SoulPylons.ITEM.get());
                output.accept(dev.soulcatcherplus.projector.SoulProjectors.DARK_ITEM.get());
                output.accept(dev.soulcatcherplus.projector.SoulProjectors.LIGHT_ITEM.get());
                output.accept(dev.soulcatcherplus.altar.SoulAltars.ITEM.get());
                output.accept(dev.soulcatcherplus.furnace.SoulFurnaces.ITEM.get());
            }).build());
    public static final SoulRegistry.Entry<EntityType<SoulRemnant>> REMNANT = SoulRegistry.register(BuiltInRegistries.ENTITY_TYPE, "soul_remnant",
        () -> EntityType.Builder.<SoulRemnant>of(SoulRemnant::new, MobCategory.MISC)
            .sized(0.6f, 0.8f).clientTrackingRange(8).updateInterval(10)
            .build(ID + ":soul_remnant"));

    public static final SoulRegistry.Entry<EntityType<SoulRavenEntity>> SOUL_RAVEN = SoulRegistry.register(BuiltInRegistries.ENTITY_TYPE, "soul_raven", () -> EntityType.Builder.<SoulRavenEntity>of(SoulRavenEntity::new, MobCategory.MISC).sized(.45f,.65f).clientTrackingRange(8).updateInterval(3).build(ID+":soul_raven"));
    public static final SoulRegistry.Entry<EntityType<SoulCourierEntity>> SOUL_COURIER = SoulRegistry.register(BuiltInRegistries.ENTITY_TYPE, "soul_courier", () -> EntityType.Builder.<SoulCourierEntity>of(SoulCourierEntity::new, MobCategory.MISC).sized(.875f,1.4875f).clientTrackingRange(8).updateInterval(3).build(ID+":soul_courier"));
    public static final SoulRegistry.Entry<EntityType<SoulShamanEntity>> SOUL_SHAMAN = SoulRegistry.register(BuiltInRegistries.ENTITY_TYPE, "soul_shaman", () -> EntityType.Builder.<SoulShamanEntity>of(SoulShamanEntity::new, MobCategory.MISC).sized(.62f,1.22f).clientTrackingRange(8).updateInterval(3).build(ID+":soul_shaman"));
    public static final SoulRegistry.Entry<EntityType<SoulWyrmEntity>> SOUL_WYRM = SoulRegistry.register(BuiltInRegistries.ENTITY_TYPE, "soul_wyrm", () -> EntityType.Builder.<SoulWyrmEntity>of(SoulWyrmEntity::new, MobCategory.MISC).sized(.85f,.875f).clientTrackingRange(10).updateInterval(1).build(ID+":soul_wyrm"));
    public static final SoulRegistry.Entry<EntityType<SoulBoltEntity>> SOUL_BOLT = SoulRegistry.register(BuiltInRegistries.ENTITY_TYPE, "soul_bolt",
        () -> EntityType.Builder.<SoulBoltEntity>of(SoulBoltEntity::new, MobCategory.MISC)
            .sized(.2f, .2f).clientTrackingRange(8).updateInterval(1).build(ID + ":soul_bolt"));
    @Override
    public void onInitialize() {
        dev.soulcatcherplus.pylon.SoulPylons.register();
        dev.soulcatcherplus.projector.SoulProjectors.register();
        dev.soulcatcherplus.flask.SoulFlasks.register();
        dev.soulcatcherplus.altar.SoulAltars.register();
        dev.soulcatcherplus.furnace.SoulFurnaces.register();
        dev.soulcatcherplus.world.AbandonedShrineFeature.register();
        dev.soulcatcherplus.event.SoulDragonBreathEffect.register();
        dev.soulcatcherplus.item.SoulConduitRecipe.register();
        SoulEnchantments.register();
        SoulData.register();
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SOUL_RAVEN.get(), SoulRavenEntity.createAttributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SOUL_COURIER.get(), SoulCourierEntity.createAttributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SOUL_SHAMAN.get(), SoulShamanEntity.createAttributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SOUL_WYRM.get(), SoulWyrmEntity.createAttributes());
        SoulAdapters.register(SOUL_RAVEN.getId(), new SoulRavenAdapter());
        SoulAdapters.register(SOUL_COURIER.getId(), new SoulCourierAdapter());
        SoulAdapters.register(SOUL_SHAMAN.getId(), new SoulShamanAdapter());
        SoulAdapters.register(SOUL_WYRM.getId(), new SoulWyrmAdapter());
        SoulAdapters.register(BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.WITHER), new dev.soulcatcherplus.companion.WitherSoulAdapter());
        SoulAdapters.register(BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.WARDEN), new dev.soulcatcherplus.companion.WardenSoulAdapter());
        SoulAdapters.register(BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.ENDER_DRAGON), new dev.soulcatcherplus.companion.DragonSoulAdapter());
        ForgottenSoulLoot.register();
        SoulNetwork.register();
        dev.soulcatcherplus.event.SoulEvents.register();
    }
}
