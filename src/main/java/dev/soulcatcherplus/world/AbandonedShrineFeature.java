// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.world;

import dev.soulcatcherplus.SoulCatcherPlus;
import java.util.Random;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.WorldGenRegistries;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.placement.ChanceConfig;
import net.minecraft.world.gen.placement.Placement;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class AbandonedShrineFeature extends Feature<NoFeatureConfig> {
    private static final String NAME = "abandoned_soul_shrine";
    private static final int CHUNKS_PER_ATTEMPT = 96;
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, SoulCatcherPlus.ID);
    private static final RegistryObject<AbandonedShrineFeature> FEATURE = FEATURES.register(NAME, AbandonedShrineFeature::new);
    private static ConfiguredFeature<?, ?> configured;

    // Each layer is read from north to south. The campfire sits on the northeast soul-sand block.
    private static final String[][] LAYERS = {
        {".rcr.", "rmssb", "cssmr", "bmcrb", ".r.r."},
        {".p.p.", "...f.", ".....", ".....", "....."},
        {".k...", ".....", ".....", ".....", "....."}
    };
    private static final int RADIUS = 2;

    private AbandonedShrineFeature() { super(NoFeatureConfig.CODEC); }

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
        MinecraftForge.EVENT_BUS.addListener(AbandonedShrineFeature::addToBiome);
    }

    public static void registerConfigured() {
        configured = WorldGenRegistries.register(WorldGenRegistries.CONFIGURED_FEATURE,
            new ResourceLocation(SoulCatcherPlus.ID, NAME),
            FEATURE.get().configured(NoFeatureConfig.INSTANCE).decorated(Placement.CHANCE.configured(new ChanceConfig(CHUNKS_PER_ATTEMPT))));
    }

    private static void addToBiome(BiomeLoadingEvent event) {
        if (event.getCategory() == Biome.Category.PLAINS || event.getCategory() == Biome.Category.FOREST) {
            event.getGeneration().getFeatures(GenerationStage.Decoration.SURFACE_STRUCTURES).add(() -> configured);
        }
    }

    @Override public boolean place(ISeedReader world, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        return world.getLevel().dimension().equals(World.OVERWORLD)
            && placeOnSurface(world, origin.offset(8, 0, 8), Rotation.getRandom(random));
    }

    public static boolean placeOnSurface(ISeedReader world, BlockPos center, Rotation rotation) {
        int lowest = world.getHeight();
        int highest = 0;
        for (int z = -RADIUS; z <= RADIUS; z++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                BlockPos column = center.offset(x, 0, z);
                if (!world.hasChunkAt(column)) return false;
                int groundY = world.getHeight(Heightmap.Type.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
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
}
