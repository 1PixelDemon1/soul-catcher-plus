// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.config;

import dev.soulcatcherplus.data.SoulAppearance;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import net.fabricmc.loader.api.FabricLoader;


/** Local owner preferences, published to the server after saving; previews remain local. */
public final class SoulClientConfig {
    public static final int DEFAULT_COLOR = dev.soulcatcherplus.data.SoulAppearance.DEFAULT_COLOR;
    public static final float DEFAULT_OPACITY = dev.soulcatcherplus.data.SoulAppearance.DEFAULT_OPACITY;
    public static final double MIN_OPACITY = 0.1;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("soulcatcherplus-client.json");
    private static final Gson JSON = new Gson();
    private static SoulAppearance saved = load();
    // The picker previews changes in memory and writes them once when closed.
    private static int previewColor = -1;
    private static float previewOpacity;

    private static SoulAppearance load() {
        if (Files.exists(FILE)) {
            try {
                // Gson 2.8 cannot populate a record's final fields.
                JsonObject data = JSON.fromJson(Files.readString(FILE), JsonObject.class);
                if (data == null) return SoulAppearance.DEFAULT;
                SoulAppearance value = new SoulAppearance(
                    GsonHelper.getAsInt(data, "color", DEFAULT_COLOR),
                    GsonHelper.getAsFloat(data, "opacity", DEFAULT_OPACITY));
                if (value.valid()) return value;
            } catch (IOException | com.google.gson.JsonParseException | NumberFormatException error) {
                com.mojang.logging.LogUtils.getLogger().warn("Cannot read {}", FILE, error);
            }
        }
        return SoulAppearance.DEFAULT;
    }

    public static int color() { return previewColor < 0 ? saved.color() : previewColor; }
    public static float opacity() {
        return Math.max((float) MIN_OPACITY, previewColor < 0 ? saved.opacity() : previewOpacity);
    }
    public static float red() { return color() == DEFAULT_COLOR ? 0.35f : (color() >> 16 & 255) / 255f; }
    public static float green() { return color() == DEFAULT_COLOR ? 0.85f : (color() >> 8 & 255) / 255f; }
    public static float blue() { return (color() & 255) / 255f; }
    public static dev.soulcatcherplus.data.SoulAppearance appearance() {
        return dev.soulcatcherplus.data.SoulAppearance.clamped(color(), opacity());
    }
    public static dev.soulcatcherplus.data.SoulAppearance savedAppearance() {
        return dev.soulcatcherplus.data.SoulAppearance.clamped(saved.color(), saved.opacity());
    }

    public static void preview(int color, float opacity) {
        previewColor = color & 0xFFFFFF;
        previewOpacity = Math.max((float) MIN_OPACITY, Math.min(1, opacity));
    }

    public static void savePreview() {
        if (previewColor < 0) return;
        saved = SoulAppearance.clamped(previewColor, Math.round(previewOpacity * 1000) / 1000f);
        try {
            Files.writeString(FILE, JSON.toJson(saved));
        } catch (IOException error) {
            com.mojang.logging.LogUtils.getLogger().warn("Cannot save {}", FILE, error);
        }
        previewColor = -1;
    }

    private SoulClientConfig() {}
}
