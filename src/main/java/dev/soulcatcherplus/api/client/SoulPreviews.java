// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.api.client;

import net.minecraft.world.entity.Entity;

/** Client-side identity for detached collection models, never world entities. */
public final class SoulPreviews {
    private static final String MARKER = "scp_collection_preview";

    /** Mark a detached entity so renderer integrations can safely isolate GUI poses. */
    public static void mark(Entity entity) { dev.soulcatcherplus.SoulData.of(entity).putBoolean(MARKER, true); }

    public static boolean isPreview(Entity entity) {
        return dev.soulcatcherplus.SoulData.of(entity).getBooleanOr(MARKER, false);
    }

    private SoulPreviews() {}
}
