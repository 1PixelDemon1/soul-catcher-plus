// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import dev.soulcatcherplus.item.SoulCage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SoulFlaskBlock extends Block implements EntityBlock {
    private static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction> FACING =
        net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Shapes.or(box(2.5, 0, 2.5, 13.5, .5, 13.5),
        box(1, .5, 1, 15, 3.5, 15), box(2, 3.5, 2, 14, 12.5, 14),
        box(1, 12.5, 1, 15, 15.5, 15), box(2.5, 15.5, 2.5, 13.5, 16, 13.5));

    SoulFlaskBlock(net.minecraft.resources.ResourceKey<Block> key) {
        super(Properties.of().setId(key).strength(1.5f, 6).sound(SoundType.GLASS).noOcclusion());
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoulFlaskTile(pos, state);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    static Component amount(int stored) {
        return Component.translatable("item.soulcatcherplus.soul_cage.energy", stored, SoulFlaskTile.CAPACITY);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
            net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SoulFlaskTile flask) flask.restore(stack);
    }

    @Override protected InteractionResult useItemOn(ItemStack cage, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(cage.getItem() instanceof SoulCage)) return InteractionResult.PASS;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SoulFlaskTile flask) {
            boolean deposit = player.isSecondaryUseActive();
            if (flask.transfer(cage, deposit)) {
                player.getInventory().setChanged();
                level.playSound(null, pos, deposit ? SoundEvents.BOTTLE_EMPTY : SoundEvents.BOTTLE_FILL,
                    SoundSource.BLOCKS, .65f, 1.1f);
            }
            player.sendOverlayMessage(amount(flask.stored()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative() && level.getBlockEntity(pos) instanceof SoulFlaskTile flask
                && flask.stored() > 0) {
            ItemStack drop = new ItemStack(this);
            flask.saveToDrop(drop);
            popResource(level, pos, drop);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
