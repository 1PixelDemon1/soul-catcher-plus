// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.soulcatcherplus.api.client.SoulVisualProvider;
import dev.soulcatcherplus.companion.CompanionBrain;
import dev.soulcatcherplus.data.SoulAppearance;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import dev.soulcatcherplus.SoulCatcherPlus;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public final class SoulVisuals {

    @FunctionalInterface interface VertexFade { float opacity(double x, double y, double z); }
    private static final Map<ResourceLocation, SoulVisualProvider> PROVIDERS = new HashMap<>();
    public static void register(ResourceLocation entityType, SoulVisualProvider provider) {
        PROVIDERS.put(entityType, provider);
    }
    /** Hide floating labels while leaving synced entity names available to maps and other mods. */
    /** Called by the client dispatcher hook; the echo replaces the departing world model. */
    public static boolean hideDepartingSoul(Entity entity) {
        return !SoulDissolves.renderingEcho() && SoulDissolves.contains(entity.getUUID());
    }
    /** Adapts the native renderer's buffers without rerendering or depending on its implementation. */
    public static <T extends Entity> MultiBufferSource companionBuffers(T entity, MultiBufferSource buffers) {
        // Dissolve echoes already supply their own tint and per-vertex fade.
        if (SoulDissolves.renderingEcho()) return buffers;
        // A renderer can dispatch another entity using its supplied source. Apply that entity's
        // texture/provider from the raw source, rather than stacking the parent's color and alpha.
        MultiBufferSource source = buffers instanceof CompanionBuffers spectral ? spectral.delegate() : buffers;
        if (!CompanionBrain.isSoul(entity)) return source;
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        ResourceLocation texture;
        try {
            texture = renderer.getTextureLocation(entity);
        } catch (UnsupportedOperationException ignored) {
            // Some native renderers are intentionally empty and have no entity texture.
            return source;
        }
        if (texture == null) return source;
        ResourceLocation type = net.minecraft.core.Registry.ENTITY_TYPE.getKey(entity.getType());
        return new CompanionBuffers(source, type, texture, SoulAppearances.of(entity));
    }
    @com.github.bsideup.jabel.Desugar
    private record CompanionBuffers(MultiBufferSource delegate, ResourceLocation type,
            ResourceLocation texture, SoulAppearance appearance) implements MultiBufferSource {
        @Override public VertexConsumer getBuffer(RenderType original) {
            return tint(delegate.getBuffer(remap(type, texture, original)), appearance, appearance.opacity(), null);
        }
    }
    static RenderType remap(ResourceLocation type, ResourceLocation texture, RenderType original) {
        SoulVisualProvider provider = PROVIDERS.get(type);
        if (provider != null) return provider.remap(original, texture);
        if (original == RenderType.entitySolid(texture) || original == RenderType.entityCutout(texture)
            || original == RenderType.entityCutoutNoCull(texture) || original == RenderType.entityCutoutNoCull(texture, false)
            || original == RenderType.entitySmoothCutout(texture) || original == RenderType.entityTranslucentCull(texture))
            return forgottenSoul(type) ? RenderType.entityTranslucentCull(texture) : RenderType.entityTranslucent(texture);
        return original;
    }
    /** Their baked shells have outward-facing surfaces; do not blend their hidden reverse sides. */
    private static boolean forgottenSoul(ResourceLocation type) {
        if (type == null || !SoulCatcherPlus.ID.equals(type.getNamespace())) return false;
        String name = type.getPath();
        return name.equals("soul_raven") || name.equals("soul_courier") || name.equals("soul_shaman") || name.equals("soul_wyrm");
    }
    static VertexConsumer tint(VertexConsumer delegate, SoulAppearance appearance, float opacity, VertexFade fade) {
        float alpha = net.minecraft.util.Mth.clamp(opacity, 0, 1);
        float red = appearance.red(), green = appearance.green(), blue = appearance.blue();
        return new VertexConsumer() {
            private float vertexAlpha = 1;
            public VertexConsumer vertex(double x, double y, double z) {
                vertexAlpha = fade == null ? 1 : net.minecraft.util.Mth.clamp(fade.opacity(x, y, z), 0, 1);
                delegate.vertex(x, y, z); return this;
            }
            public VertexConsumer color(int r, int g, int b, int a) {
                delegate.color((int)(r * red), (int)(g * green), (int)(b * blue), (int)(a * alpha * vertexAlpha)); return this;
            }
            public VertexConsumer uv(float u, float v) { delegate.uv(u, v); return this; }
            public VertexConsumer overlayCoords(int u, int v) { delegate.overlayCoords(u, v); return this; }
            public VertexConsumer uv2(int u, int v) { delegate.uv2(u, v); return this; }
            public VertexConsumer normal(float x, float y, float z) { delegate.normal(x, y, z); return this; }
            public void endVertex() { delegate.endVertex(); }
        };
    }
    private SoulVisuals() {}
}
