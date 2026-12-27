// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.world;

import dev.soulcatcherplus.SoulRegistry;
import dev.soulcatcherplus.SoulCatcherPlus;
import java.util.Random;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.BlockPos;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.ChanceDecoratorConfiguration;
import net.minecraft.world.level.levelgen.placement.FeatureDecorator;

public final class AbandonedShrineFeature extends Feature<NoneFeatureConfiguration> {
    private static final String NAME = "abandoned_soul_shrine";
    private static final int CHUNKS_PER_ATTEMPT = 96;
    private static final SoulRegistry.Entry<AbandonedShrineFeature> FEATURE = SoulRegistry.register(net.minecraft.core.Registry.FEATURE, NAME, AbandonedShrineFeature::new);
    private static ConfiguredFeature<?, ?> configured;

    // Each layer is read from north to south. The campfire sits on the northeast soul-sand block.
    private static final String[][] LAYERS = {
        {".rcr.", "rmssb", "cssmr", "bmcrb", ".r.r."},
        {".p.p.", "...f.", ".....", ".....", "....."},
        {".k...", ".....", ".....", ".....", "....."}
    };
    private static final int RADIUS = 2;

    private AbandonedShrineFeature() { super(NoneFeatureConfiguration.CODEC); }



    public static void registerConfigured() {
        configured = BuiltinRegistries.register(BuiltinRegistries.CONFIGURED_FEATURE,
            new ResourceLocation(SoulCatcherPlus.ID, NAME),
            FEATURE.get().configured(NoneFeatureConfiguration.INSTANCE).decorated(FeatureDecorator.CHANCE.configured(new ChanceDecoratorConfiguration(CHUNKS_PER_ATTEMPT))));
    }



    @Override public boolean place(WorldGenLevel world, ChunkGenerator generator, Random random, BlockPos origin, NoneFeatureConfiguration config) {
        return world.getLevel().dimension().equals(Level.OVERWORLD)
            && placeOnSurface(world, origin.offset(8, 0, 8), Rotation.getRandom(random));
    }

    public static boolean placeOnSurface(WorldGenLevel world, BlockPos center, Rotation rotation) {
        int lowest = world.getHeight();
        int highest = 0;
        for (int z = -RADIUS; z <= RADIUS; z++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                BlockPos column = center.offset(x, 0, z);
                if (!world.hasChunkAt(column)) return false;
                int groundY = world.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
                if (groundY < 0 || !isNaturalGround(world.getBlockState(new BlockPos(column.getX(), groundY, column.getZ())))) return false;
                lowest = Math.min(lowest, groundY);
                highest = Math.max(highest, groundY);
            }
        }
        if (highest - lowest > 1 || highest + LAYERS.length > world.getHeight()) return false;

        BlockPos floor = new BlockPos(center.getX(), highest, center.getZ());
        for (int y = 0; y < LAYERS.length; y++) {
            for (int z = 0; z < LAYERS[y].length; z++) {
                String row = LAYERS[y][z];
                for (int x = 0; x < row.length(); x++) {
                    BlockState state = blockFor(row.charAt(x));
                    if (state == null) continue;
                    BlockPos offset = new BlockPos(x - RADIUS, y, z - RADIUS).rotate(rotation);
                    world.setBlock(floor.offset(offset), state, 2);
                }
            }
        }
        return true;
    }

    private static boolean isNaturalGround(BlockState state) {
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
        registerConfigured();
        net.fabricmc.fabric.api.biome.v1.BiomeModifications.addFeature(
            net.fabricmc.fabric.api.biome.v1.BiomeSelectors.categories(Biome.BiomeCategory.PLAINS, Biome.BiomeCategory.FOREST),
            GenerationStep.Decoration.SURFACE_STRUCTURES, net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.Registry.CONFIGURED_FEATURE_REGISTRY, new ResourceLocation(SoulCatcherPlus.ID, NAME)));
    }
}
