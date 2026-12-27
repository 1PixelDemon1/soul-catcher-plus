// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.world;

import net.minecraft.core.registries.BuiltInRegistries;
import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class AbandonedShrineFeature extends Feature<NoneFeatureConfiguration> {
    static { SoulRegistry.register(BuiltInRegistries.FEATURE, "abandoned_soul_shrine", AbandonedShrineFeature::new); }
    private static final TagKey<Biome> SHRINE_BIOMES = TagKey.create(Registries.BIOME,
        new ResourceLocation(SoulCatcherPlus.ID, "has_abandoned_soul_shrine"));

    // Each layer is read from north to south. The campfire sits on the northeast soul-sand block.
    private static final String[][] LAYERS = {
        {".rcr.", "rmssb", "cssmr", "bmcrb", ".r.r."},
        {".p.p.", "...f.", ".....", ".....", "....."},
        {".k...", ".....", ".....", ".....", "....."}
    };
    private static final int RADIUS = 2;

    private AbandonedShrineFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var world = context.level();
        if (!world.getLevel().dimension().equals(Level.OVERWORLD)) return false;
        BlockPos center = context.origin().offset(8, 0, 8);
        // Decoration begins at the bottom of the chunk; use the biome at the actual ruin site.
        BlockPos surface = world.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, center);
        return world.getBiome(surface).is(SHRINE_BIOMES)
            && placeOnSurface(world, center, Rotation.getRandom(context.random()));
    }

    public static boolean placeOnSurface(LevelAccessor world, BlockPos center, Rotation rotation) {
        int lowest = world.getMaxBuildHeight();
        int highest = world.getMinBuildHeight();
        for (int z = -RADIUS; z <= RADIUS; z++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                BlockPos column = center.offset(x, 0, z);
                if (!world.hasChunkAt(column)) return false;
                int groundY = world.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
                if (groundY < world.getMinBuildHeight() || !isNaturalGround(new BlockPos(column.getX(), groundY, column.getZ()), world)) return false;
                lowest = Math.min(lowest, groundY);
                highest = Math.max(highest, groundY);
            }
        }
        if (highest - lowest > 1 || highest + LAYERS.length > world.getMaxBuildHeight()) return false;

        BlockPos floor = new BlockPos(center.getX(), highest, center.getZ());
        for (int y = 0; y < LAYERS.length; y++) {
            for (int z = 0; z < LAYERS[y].length; z++) {
                String row = LAYERS[y][z];
                for (int x = 0; x < row.length(); x++) {
                    BlockState state = blockFor(row.charAt(x));
                    if (state == null) continue;
                    BlockPos offset = new BlockPos(x - RADIUS, y, z - RADIUS).rotate(rotation);
                    world.setBlock(floor.offset(offset), state, Block.UPDATE_CLIENTS);
                }
            }
        }
        return true;
    }

    private static boolean isNaturalGround(BlockPos pos, LevelAccessor world) {
        BlockState state = world.getBlockState(pos);
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT)
            || state.is(Blocks.PODZOL) || state.is(Blocks.STONE);
    }

    private static BlockState blockFor(char symbol) {
        return switch (symbol) {
            case 'b' -> Blocks.STONE_BRICKS.defaultBlockState();
            case 'c' -> Blocks.COBBLESTONE.defaultBlockState();
            case 'm' -> Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
            case 'r' -> Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            case 's' -> Blocks.SOUL_SAND.defaultBlockState();
            case 'p' -> Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            case 'k' -> Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
            case 'f' -> Blocks.SOUL_CAMPFIRE.defaultBlockState();
            default -> null;
        };
    }

    // Trigger static registry entries during mod initialization.
    public static void register() {
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.addFeature(
            net.fabricmc.fabric.api.biome.v1.BiomeSelectors.tag(SHRINE_BIOMES),
            net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES,
            net.minecraft.resources.ResourceKey.create(Registries.PLACED_FEATURE,
                new ResourceLocation(SoulCatcherPlus.ID, "abandoned_soul_shrine")));
    }
}
