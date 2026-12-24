// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.flask;

import net.minecraft.block.Block;
import dev.soulcatcherplus.item.SoulCage;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

public final class SoulFlaskBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = VoxelShapes.or(box(2.5, 0, 2.5, 13.5, .5, 13.5),
        box(1, .5, 1, 15, 3.5, 15), box(2, 3.5, 2, 14, 12.5, 14),
        box(1, 12.5, 1, 15, 15.5, 15), box(2.5, 15.5, 2.5, 13.5, 16, 13.5));

    SoulFlaskBlock() {
        super(Properties.of(Material.GLASS).harvestTool(net.minecraftforge.common.ToolType.PICKAXE).strength(1.5f, 6).sound(SoundType.GLASS).noOcclusion());
    }

    @Override protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockItemUseContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public boolean hasTileEntity(BlockState state) { return true; }
    @Override public TileEntity createTileEntity(BlockState state, IBlockReader world) { return new SoulFlaskTile(); }
    @Override public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        return SHAPE;
    }

    private static ITextComponent amount(int stored) {
        return new TranslationTextComponent("item.soulcatcherplus.soul_cage.energy", stored, SoulFlaskTile.CAPACITY);
    }

    @Override public void appendHoverText(ItemStack stack, IBlockReader level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(amount(SoulFlaskTile.readEnergy(stack.getTagElement("BlockEntityTag"))));
    }

    @Override public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player,
            Hand hand, BlockRayTraceResult hit) {
        ItemStack cage = player.getItemInHand(hand);
        if (!(cage.getItem() instanceof SoulCage)) return ActionResultType.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SoulFlaskTile flask) {
            boolean deposit = player.isSecondaryUseActive();
            if (flask.transfer(cage, deposit)) {
                player.inventory.setChanged();
                level.playSound(null, pos, deposit ? SoundEvents.BOTTLE_EMPTY : SoundEvents.BOTTLE_FILL,
                    SoundCategory.BLOCKS, .65f, 1.1f);
            }
            player.displayClientMessage(amount(flask.stored()), true);
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    @Override public void playerWillDestroy(World level, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof SoulFlaskTile flask
                && flask.stored() > 0) {
            ItemStack drop = new ItemStack(this);
            drop.getOrCreateTagElement("BlockEntityTag").putInt(SoulFlaskTile.ENERGY, flask.stored());
            Block.popResource(level, pos, drop);
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
