package com.yazzooyazoo.cwflash.suit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A two block tall display for a suit. Right click to swap suits with it, or use a suit ring on it
 * to move a suit between the ring and the stand.
 */
public class SuitStandBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private static final VoxelShape BASE = Block.box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape CANOPY = Block.box(0, 14, 0, 16, 16, 16);

    public SuitStandBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape back = switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 2);
            case EAST -> Block.box(0, 0, 0, 2, 16, 16);
            case WEST -> Block.box(14, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 14, 16, 16, 16);
        };
        VoxelShape mannequin = Block.box(4, 0, 4, 12, 16, 12);
        return Shapes.or(back, mannequin, isLower(state) ? BASE : CANOPY);
    }

    private static boolean isLower(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    private static BlockPos otherHalf(BlockState state, BlockPos pos) {
        return isLower(state) ? pos.above() : pos.below();
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        if (above.getY() >= context.getLevel().getMaxBuildHeight() || !context.getLevel().getBlockState(above).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return isLower(state) || level.getBlockState(pos.below()).is(this);
    }

    /** Breaking one half removes the other. */
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (neighborPos.equals(otherHalf(state, pos)) && !neighbor.is(this)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // The lower half is the one that drops the item, so in creative it is removed quietly first.
        BlockPos below = pos.below();
        if (!level.isClientSide && player.isCreative() && !isLower(state) && level.getBlockState(below).is(this)) {
            level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SuitStandBlockEntity stand) {
            Containers.dropContents(level, pos, stand.getOutfit());
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos base = isLower(state) ? pos : pos.below();
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(base) instanceof SuitStandBlockEntity stand)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            interact(stand, player, player.getItemInHand(hand));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void interact(SuitStandBlockEntity stand, Player player, ItemStack held) {
        if (held.getItem() instanceof SuitRingItem) {
            NonNullList<ItemStack> fromRing = SuitRingItem.getOutfit(held);
            SuitRingItem.setOutfit(held, stand.getOutfit());
            stand.setOutfit(fromRing);
        } else if (held.getItem() instanceof SuitArmorItem piece) {
            List<ItemStack> outfit = stand.getOutfit();
            int index = Outfits.SLOTS.indexOf(piece.getEquipmentSlot());
            ItemStack previous = outfit.get(index);
            outfit.set(index, held.copy());
            player.setItemInHand(InteractionHand.MAIN_HAND, previous);
            stand.contentsChanged();
        } else if (Outfits.exchange(player, stand.getOutfit())) {
            stand.contentsChanged();
        }
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isLower(state) ? new SuitStandBlockEntity(pos, state) : null;
    }
}
