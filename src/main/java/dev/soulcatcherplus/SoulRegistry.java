// SPDX-License-Identifier: MIT
package dev.soulcatcherplus;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

public final class SoulRegistry {
    private SoulRegistry() {}

    @com.github.bsideup.jabel.Desugar
    public record Entry<T>(ResourceLocation id, T value) implements Supplier<T> {
        public ResourceLocation getId() { return id; }
        @Override public T get() { return value; }
    }

    public static <T, V extends T> Entry<V> register(Registry<T> registry, String path, Supplier<V> factory) {
        ResourceLocation id = new ResourceLocation(SoulCatcherPlus.ID, path);
        return new Entry<>(id, Registry.register(registry, id, factory.get()));
    }

    public static <T extends net.minecraft.world.inventory.AbstractContainerMenu> Entry<net.minecraft.world.inventory.MenuType<T>> menu(
            String path, net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry.ExtendedClientHandlerFactory<T> factory) {
        ResourceLocation id = new ResourceLocation(SoulCatcherPlus.ID, path);
        return new Entry<>(id, net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry.registerExtended(id, factory));
    }
}
