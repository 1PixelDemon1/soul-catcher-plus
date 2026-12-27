// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import net.minecraft.world.level.block.Block;
import dev.soulcatcherplus.item.SoulCage;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import java.util.List;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

public final class SoulFlaskBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Shapes.or(box(2.5, 0, 2.5, 13.5, .5, 13.5),
        box(1, .5, 1, 15, 3.5, 15), box(2, 3.5, 2, 14, 12.5, 14),
        box(1, 12.5, 1, 15, 15.5, 15), box(2.5, 15.5, 2.5, 13.5, 16, 13.5));

    SoulFlaskBlock() {
        super(Properties.of(Material.GLASS).strength(1.5f, 6).sound(SoundType.GLASS).noOcclusion());
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public BlockEntity newBlockEntity(BlockGetter world) { return new SoulFlaskTile(); }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static Component amount(int stored) {
        return new TranslatableComponent("item.soulcatcherplus.soul_cage.energy", stored, SoulFlaskTile.CAPACITY);
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(amount(SoulFlaskTile.readEnergy(stack.getTagElement("BlockEntityTag"))));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        ItemStack cage = player.getItemInHand(hand);
        if (!(cage.getItem() instanceof SoulCage)) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SoulFlaskTile flask) {
            boolean deposit = player.isSecondaryUseActive();
            if (flask.transfer(cage, deposit)) {
                player.inventory.setChanged();
                level.playSound(null, pos, deposit ? SoundEvents.BOTTLE_EMPTY : SoundEvents.BOTTLE_FILL,
                    SoundSource.BLOCKS, .65f, 1.1f);
            }
            player.displayClientMessage(amount(flask.stored()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof SoulFlaskTile flask
                && flask.stored() > 0) {
            ItemStack drop = new ItemStack(this);
            drop.getOrCreateTagElement("BlockEntityTag").putInt(SoulFlaskTile.ENERGY, flask.stored());
            Block.popResource(level, pos, drop);
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
