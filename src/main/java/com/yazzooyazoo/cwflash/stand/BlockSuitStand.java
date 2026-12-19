package com.yazzooyazoo.cwflash.stand;

import com.yazzooyazoo.cwflash.CWFlash;
import com.yazzooyazoo.cwflash.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.Mirror;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * A two block tall display for a suit. Right click to swap suits with it, or use one of SpeedsterHeroes'
 * suit rings on it to move a suit between the ring and the stand.
 */
public class BlockSuitStand extends Block {
    public enum Half implements IStringSerializable {
        LOWER, UPPER;

        @Override
        public String getName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyEnum<Half> HALF = PropertyEnum.create("half", Half.class);

    private static final int UPPER_BIT = 4;

    public BlockSuitStand(String name, MapColor color) {
        super(Material.IRON, color);
        setRegistryName(CWFlash.id(name));
        setUnlocalizedName(CWFlash.MOD_ID + "." + name);
        setCreativeTab(ModBlocks.TAB);
        setHardness(2.5F);
        setHarvestLevel("pickaxe", 0);
        setSoundType(SoundType.METAL);
        setLightLevel(10 / 15F);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(HALF, Half.LOWER));
    }

    private static boolean isLower(IBlockState state) {
        return state.getValue(HALF) == Half.LOWER;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, new IProperty[] {FACING, HALF});
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (isLower(state) ? 0 : UPPER_BIT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.getHorizontal(meta & 3))
                .withProperty(HALF, (meta & UPPER_BIT) == 0 ? Half.LOWER : Half.UPPER);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return pos.getY() < world.getHeight() - 1 && super.canPlaceBlockAt(world, pos) && super.canPlaceBlockAt(world, pos.up());
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side, float hitX, float hitY, float hitZ,
                                            int meta, EntityLivingBase placer, EnumHand hand) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        world.setBlockState(pos.up(), state.withProperty(HALF, Half.UPPER), 3);
    }

    /** Breaking one half removes the other. Only the lower half drops the item. */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block changed, BlockPos from) {
        BlockPos other = isLower(state) ? pos.up() : pos.down();
        if (from.equals(other) && world.getBlockState(other).getBlock() != this) {
            if (isLower(state) && !world.isRemote) {
                dropBlockAsItem(world, pos, state, 0);
            }
            world.setBlockToAir(pos);
        }
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        // In creative the lower half is removed quietly first, so that it does not drop anything.
        BlockPos below = pos.down();
        if (player.capabilities.isCreativeMode && !isLower(state) && world.getBlockState(below).getBlock() == this) {
            world.setBlockState(below, Blocks.AIR.getDefaultState(), 2);
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return isLower(state) ? super.getItemDropped(state, random, fortune) : Items.AIR;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileSuitStand) {
            for (ItemStack piece : ((TileSuitStand) tile).getOutfit()) {
                InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), piece);
            }
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing side, float hitX, float hitY, float hitZ) {
        if (hand != EnumHand.MAIN_HAND) {
            return false;
        }
        TileEntity tile = world.getTileEntity(isLower(state) ? pos : pos.down());
        if (!world.isRemote && tile instanceof TileSuitStand) {
            interact((TileSuitStand) tile, player, player.getHeldItem(hand));
        }
        return true;
    }

    private static void interact(TileSuitStand stand, EntityPlayer player, ItemStack held) {
        int place = held.isEmpty() ? -1 : Outfits.placeFor(held);
        if (Outfits.isRing(held)) {
            if (Outfits.fitsInRing(stand.getOutfit())) {
                NonNullList<ItemStack> fromRing = Outfits.fromRing(held);
                Outfits.intoRing(held, stand.getOutfit());
                stand.setOutfit(fromRing);
            }
        } else if (place >= 0) {
            ItemStack previous = stand.getOutfit().get(place);
            stand.getOutfit().set(place, held.splitStack(1));
            if (held.isEmpty()) {
                player.setHeldItem(EnumHand.MAIN_HAND, previous);
            } else if (!previous.isEmpty() && !player.inventory.addItemStackToInventory(previous)) {
                player.dropItem(previous, false);
            }
            stand.contentsChanged();
        } else if (Outfits.exchange(player, stand.getOutfit())) {
            stand.contentsChanged();
        }
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return isLower(state);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileSuitStand();
    }
}
